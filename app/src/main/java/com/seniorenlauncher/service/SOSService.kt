package com.seniorenlauncher.service
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.QuickContact
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.seniorenlauncher.MainActivity
import com.seniorenlauncher.data.telegram.TelegramClient
import com.seniorenlauncher.data.telegram.TgCallManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/** Where the last SOS stands, for the UI. */
sealed interface SosStatus {
    data object Idle : SosStatus
    data object Sending : SosStatus
    data class Sent(val sms: Int, val telegram: Int, val called: Boolean) : SosStatus
    data class Failed(val reason: SosFailure) : SosStatus
    /** The senior hung up before anyone answered: "Stop calling for help?" until [deadlineMs]. */
    data class AskStop(val deadlineMs: Long) : SosStatus
    /** Stopped from a distance (#SOS_STOP) by [by]; shown to the senior until they close it. */
    data class Stopped(val by: String) : SosStatus
}

enum class SosFailure { NoContacts, NoSimNoTelegram, SendFailed }

/** What an alarm can use on this phone. Everything it can't goes over Telegram, which needs no permission. */
internal data class SosRoutes(val sms: Boolean, val phone: Boolean) {
    companion object {
        fun of(hasSim: Boolean, maySms: Boolean, mayCall: Boolean) = SosRoutes(sms = hasSim && maySms, phone = hasSim && mayCall)
    }
}

class SOSService : Service() {
    companion object {
        private val _status = MutableStateFlow<SosStatus>(SosStatus.Idle)
        val status: StateFlow<SosStatus> = _status.asStateFlow()

        /** Close the result screen. */
        fun clearStatus() { _status.value = SosStatus.Idle }

        /** Starts the SOS chain; the status is "Sending" right away, so the SOS screen shows progress at once. */
        fun start(context: Context) {
            _status.value = SosStatus.Sending
            ContextCompat.startForegroundService(context, Intent(context, SOSService::class.java).putExtra(STARTED, asked.incrementAndGet()))
        }

        /** An SOS is under way or has been sent and the senior has not said "I'm safe" yet. */
        fun isActive(): Boolean = _status.value.let { it is SosStatus.Sending || it is SosStatus.Sent || it is SosStatus.AskStop }

        /** Put at the start of every SOS message so a caregiver's phone with this app can recognise it. */
        const val SOS_MARKER = "\uD83C\uDD98 "

        /** Answered and this long: someone really talked with the senior (shorter = maybe voicemail). */
        private const val TALKED_SECONDS = 10L
        /** How long "Stop calling for help?" waits before calling on. */
        const val ASK_SECONDS = 15
        /** The longest the messages wait for a fresh location fix. */
        private const val LOCATION_WAIT_MS = 10_000L
        /** Without a fresh fix in time, a last known location up to this old is still sent. */
        private const val LAST_LOCATION_MAX_AGE_MS = 15 * 60_000L

        private const val STARTED = "started"

        /** Guards what a stop and the running alarm both change. */
        private val lock = Any()
        /** The alarms under way: a stop cancels them, also while the messages are still being sent. */
        private val runs = mutableSetOf<Job>()
        /** Counts the alarms asked for with [start]. Those up to [stoppedUpTo] were stopped and may not begin any more. */
        private val asked = java.util.concurrent.atomic.AtomicLong()
        private var stoppedUpTo = 0L
        /** An SOS call is being placed or is under way (and not a call of the senior's own). */
        @Volatile private var calling = false
        @Volatile private var stopCalls = false
        @Volatile private var askDecision: CompletableDeferred<Boolean>? = null
        /** Who got the alarm, or may have got it while it was still being sent: they are told when it is over. */
        private val alarmSmsTo = mutableSetOf<String>()
        private val alarmTgTo = mutableSetOf<Long>()

        /** Stop calling the SOS contacts (no message). */
        fun stopCalling() { stopCalls = true }

        /** "Keep calling" on the "Stop calling for help?" screen. */
        fun keepCalling() { askDecision?.complete(false) }

        /**
         * "I'm safe": stop calling, put the sound settings back, and tell everyone who got the alarm
         * that it was a false alarm.
         */
        fun imSafe(context: Context) {
            end(context, i18n(R.string.sos_false_alarm_msg), SosStatus.Idle)
        }

        /**
         * "#SOS_STOP": [by] ends the alarm from a distance. Nobody is called any more, and everyone who got the alarm is told
         * who stopped it. A call that is still ringing ends; when somebody is talking with the senior, that goes on.
         * False when there is no alarm to stop.
         */
        fun stopRemotely(context: Context, by: String): Boolean {
            if (!isActive()) return false
            val wasCalling = calling
            end(context, i18n(R.string.sos_stopped_msg, by), SosStatus.Stopped(by))
            if (wasCalling) CoroutineScope(Dispatchers.Main).launch { hangUpIfRinging() }
            return true
        }

        private suspend fun hangUpIfRinging() {
            // Telegram gives a new call its number a moment later; without it the other phone would go on ringing.
            withTimeoutOrNull(5_000) { while (TgCallManager.current.value.let { it != null && it.outgoing && it.id == 0 }) delay(100) }
            val tg = TgCallManager.current.value
            if (tg != null && tg.outgoing && (tg.phase is com.seniorenlauncher.data.telegram.TgCallPhase.Outgoing || tg.phase is com.seniorenlauncher.data.telegram.TgCallPhase.Connecting)) {
                TgCallManager.hangUp()
                return
            }
            @Suppress("DEPRECATION")
            val state = SeniorInCallService.currentCall.value?.state ?: return
            if (state == android.telecom.Call.STATE_CONNECTING || state == android.telecom.Call.STATE_DIALING) SeniorInCallService.endCall()
        }

        /** Ends the alarm, whatever it is doing, and sends [text] to everyone who got it. */
        private fun end(context: Context, text: String, status: SosStatus) {
            val ctx = context.applicationContext
            val sms: List<String>
            val tg: List<Long>
            synchronized(lock) {
                stoppedUpTo = asked.get()
                stopCalls = true
                askDecision?.complete(true)
                runs.forEach { it.cancel() }
                sms = alarmSmsTo.toList(); tg = alarmTgTo.toList()
                alarmSmsTo.clear(); alarmTgTo.clear()
                _status.value = status
            }
            com.seniorenlauncher.util.EmergencyAudio.restore(ctx)
            if (sms.isNotEmpty() || tg.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    @Suppress("DEPRECATION")
                    val smsManager = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ctx.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
                    } catch (e: Exception) { null }
                    sms.forEach { n -> try { smsManager?.let { send(it, n, text) } } catch (e: Exception) { Log.w("SOSService", "false alarm sms", e) } }
                    tg.forEach { id -> try { TelegramClient.sendText(id, text) } catch (e: Exception) { Log.w("SOSService", "false alarm tg", e) } }
                    Log.i("SOSService", "end of the alarm sent: sms=${sms.size} telegram=${tg.size}")
                }
            }
        }

        /** In parts when it is long: an SMS of one piece holds only 70 letters in Russian or Arabic. */
        private fun send(manager: SmsManager, number: String, text: String) {
            val parts = try { manager.divideMessage(text) } catch (e: Exception) { null }
            if (parts == null || parts.size < 2) manager.sendTextMessage(number, null, text, null, null)
            else manager.sendMultipartTextMessage(number, null, parts, null, null)
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val tag = "SOSService"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Nothing is sent yet: don't say "your location has been sent" before it was.
        val notification = NotificationCompat.Builder(this, LauncherApp.CH_SOS)
            .setContentTitle(i18n(R.string.sos_alarm_actief))
            .setContentText(i18n(R.string.sos_sending))
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        startInForeground(notification)

        // Lazy: it may only start once a stop can find it.
        val run = scope.launch(start = CoroutineStart.LAZY) {
            try {
                processSOS()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Fout bij uitvoeren SOS", e)
            }
        }
        val number = intent?.getLongExtra(STARTED, 0L) ?: 0L
        synchronized(lock) {
            if (number in 1..stoppedUpTo) { Log.i(tag, "stopped before it began"); run.cancel() }
            else {
                // Only people who got this alarm are told how it ended.
                if (runs.isEmpty()) { alarmSmsTo.clear(); alarmTgTo.clear() }
                runs += run
            }
        }
        scope.launch {
            run.start()
            run.join()
            val last = synchronized(lock) { runs -= run; runs.isEmpty() }
            // We stoppen de service niet direct, zodat de intercom-modus actief kan blijven
            delay(10000)
            if (last && synchronized(lock) { runs.isEmpty() }) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun processSOS() {
        val context = applicationContext
        _status.value = SosStatus.Sending
        // Silent mode / Do Not Disturb must not hide the call-back.
        com.seniorenlauncher.util.EmergencyAudio.enable(context)
        val dao = LauncherApp.instance.database.contactDao()
        val sosContacts = dao.getSosContacts().first()

        if (sosContacts.isEmpty()) {
            Log.w(tag, "Geen SOS contacten gevonden")
            reportFailure(SosFailure.NoContacts)
            return
        }

        // 1. Locatie ophalen (bounded: the messages must not wait for a GPS fix indoors)
        val location = try {
            getLocation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "Fout bij ophalen locatie", e)
            null
        }

        val mapsUrl = location?.let { "https://www.google.com/maps?q=${it.latitude},${it.longitude}" }
        val message = SOS_MARKER + if (mapsUrl != null) {
            i18n(R.string.sionro_noodgeval_ik_heb_direct, mapsUrl)
        } else {
            i18n(R.string.sionro_noodgeval_ik_heb_direct_2)
        }

        // 2. SMS to every SOS contact when there is a SIM and it is allowed; wait for each send result.
        val hasSim = com.seniorenlauncher.util.SimUtil.hasUsableSim(this)
        val routes = SosRoutes.of(hasSim, maySms = allowed(Manifest.permission.SEND_SMS), mayCall = allowed(Manifest.permission.CALL_PHONE))
        val smsOk = java.util.Collections.synchronizedSet(mutableSetOf<String>())
        if (routes.sms) {
            coroutineScope {
                sosContacts.map { contact ->
                    async {
                        if (reaching(alarmSmsTo, contact.phoneNumber) { sendSmsConfirmed(contact.phoneNumber, message) }) {
                            smsOk += contact.phoneNumber
                            Log.d(tag, "SOS SMS verstuurd naar ${contact.name}")
                        } else Log.w(tag, "SOS SMS mislukt naar ${contact.name}")
                    }
                }.awaitAll()
            }
        } else Log.w(tag, if (hasSim) "no permission for SMS: SOS over Telegram" else "Geen SIM-kaart: SOS via Telegram")

        // 3. Telegram for every contact the SMS did not reach (all of them without SMS), and to call them there
        // when the phone itself can't.
        var tgOk = 0
        val tgTargets = mutableListOf<Pair<Long, String>>()
        val needTelegram = sosContacts.filter { it.phoneNumber !in smsOk }
        if (needTelegram.isNotEmpty() || !routes.phone) {
            if (TelegramClient.awaitReady(context)) {
                for (contact in sosContacts) {
                    val chatId = TelegramClient.chatForPhone(contact.phoneNumber) ?: continue
                    tgTargets += chatId to contact.name
                    if (contact in needTelegram && reaching(alarmTgTo, chatId) { TelegramClient.sendTextConfirmed(chatId, message) }) {
                        tgOk++
                        Log.d(tag, "SOS Telegram verstuurd naar ${contact.name}")
                    }
                }
            } else Log.w(tag, "Telegram niet beschikbaar voor SOS")
        }

        // 4. Calls: phone calls with a SIM (when allowed), otherwise Telegram calls (on speaker).
        val canCall = routes.phone || tgTargets.isNotEmpty()
        val sent = smsOk.size + tgOk
        Log.i(tag, "SOS result: sim=$hasSim $routes sms=${smsOk.size} telegram=$tgOk canCall=$canCall")
        currentCoroutineContext().ensureActive()
        if (sent == 0 && !canCall) {
            reportFailure(if (hasSim) SosFailure.SendFailed else SosFailure.NoSimNoTelegram)
            return
        }
        val run = currentCoroutineContext()
        synchronized(lock) {
            run.ensureActive()
            stopCalls = false
            _status.value = SosStatus.Sent(sms = smsOk.size, telegram = tgOk, called = canCall)
        }
        updateNotification(i18n(R.string.sos_alarm_actief), i18n(R.string.sos_sent_summary, smsOk.size, tgOk))
        if (canCall) callUntilAnswered(sosContacts, tgTargets, routes.phone)
    }

    /** Keeps [who] on the list of people who got the alarm, unless [send] failed. On it from the start: a stop may come in between. */
    private suspend fun <T> reaching(list: MutableSet<T>, who: T, send: suspend () -> Boolean): Boolean {
        val run = currentCoroutineContext()
        val added = synchronized(lock) { run.ensureActive(); list.add(who) }
        val ok = send()
        if (!ok && added) synchronized(lock) { if (run.isActive) list.remove(who) }
        return ok
    }

    /** How an SOS call went. */
    private data class Outcome(val answered: Boolean, val talkedSec: Long, val seniorHungUp: Boolean)

    /**
     * Calls the SOS contacts in turn (up to three rounds; calling the same person again within 15
     * minutes rings through "repeat callers" on most phones):
     * - answered and talked for a while (either side hung up) -> someone knows: stop;
     * - the senior hung up before anyone answered (or within a few seconds) -> ask "Stop calling for
     *   help?" with a countdown; no answer = keep calling;
     * - no answer, busy, declined, or a very short answered call (voicemail) -> next contact.
     */
    private suspend fun callUntilAnswered(contacts: List<QuickContact>, tg: List<Pair<Long, String>>, byPhone: Boolean) {
        val count = if (byPhone) contacts.size else tg.size
        repeat(3) { round ->
            for (i in 0 until count) {
                if (stopCalls) return
                calling = true
                val o = try { if (byPhone) phoneCallAndWait(contacts[i].phoneNumber) else tgCallAndWait(tg[i]) } finally { calling = false }
                Log.i(tag, "SOS call round ${round + 1}, contact ${i + 1}: $o")
                if (stopCalls) return
                when {
                    o.answered && o.talkedSec >= TALKED_SECONDS -> { Log.i(tag, "SOS: someone answered, stop calling"); return }
                    o.seniorHungUp -> if (askToStop()) return
                    else -> Unit
                }
                delay(3000)
            }
        }
    }

    /** "Stop calling for help?" Returns true when the senior chose "I'm safe". */
    private suspend fun askToStop(): Boolean {
        val decision = CompletableDeferred<Boolean>()
        askDecision = decision
        val before = _status.value
        _status.value = SosStatus.AskStop(System.currentTimeMillis() + ASK_SECONDS * 1000L)
        try {
            // NAV_SOS_ASK_STOP: MainActivity shows itself over the lock screen for it.
            startActivity(com.seniorenlauncher.util.NavIntents.main(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("NAVIGATE_TO", com.seniorenlauncher.MainActivity.NAV_SOS_ASK_STOP))
        } catch (e: Exception) { Log.w(tag, "open ask screen", e) }
        val stop = try { withTimeoutOrNull(ASK_SECONDS * 1000L) { decision.await() } ?: false } finally { askDecision = null }
        Log.i(tag, "SOS ask-stop answer: ${if (stop) "I'm safe" else "keep calling"}")
        if (stop) return true
        if (_status.value is SosStatus.AskStop) _status.value = before
        return false
    }

    /** Places a phone call and waits until it ends. */
    private suspend fun phoneCallAndWait(number: String): Outcome {
        SeniorInCallService.setForceSpeaker(true)
        val start = System.currentTimeMillis()
        if (!makeEmergencyCall(number)) return Outcome(false, 0, false)
        val tm = getSystemService(TelephonyManager::class.java)
        @Suppress("DEPRECATION")
        fun lineBusy(): Boolean = try {
            (tm?.callState ?: TelephonyManager.CALL_STATE_IDLE) != TelephonyManager.CALL_STATE_IDLE
        } catch (e: Exception) { false }
        fun inCall(): Boolean = SeniorInCallService.currentCall.value != null || lineBusy()
        withTimeoutOrNull(15_000) { while (!inCall()) delay(300) } ?: return Outcome(false, 0, false)
        withTimeoutOrNull(20 * 60_000L) { while (inCall()) delay(500) }
        val end = System.currentTimeMillis()
        // The in-call service (launcher = default phone app) tells us who hung up and whether it was answered.
        SeniorInCallService.lastCallEnd.value?.takeIf { it.endedAt >= start }?.let { e ->
            val talked = e.activeMs / 1000
            val local = e.cause == android.telecom.DisconnectCause.LOCAL
            return Outcome(e.answered, talked, seniorHungUp = local && (!e.answered || talked < TALKED_SECONDS))
        }
        // Otherwise we only know how long the line was busy, ringing included (~30 s).
        val sec = ((end - start) / 1000 - 30).coerceAtLeast(0)
        return Outcome(answered = sec >= 25, talkedSec = sec, seniorHungUp = false)
    }

    /** Places a Telegram call and waits until it ends. */
    private suspend fun tgCallAndWait(target: Pair<Long, String>): Outcome {
        withContext(Dispatchers.Main) { TgCallManager.start(applicationContext, target.first, target.second, speaker = true) }
        var activeSince = 0L
        var endedLocally = false
        withTimeoutOrNull(20 * 60_000L) {
            delay(1000)
            while (true) {
                val c = TgCallManager.current.value ?: break
                val ph = c.phase
                if (ph is com.seniorenlauncher.data.telegram.TgCallPhase.Active) activeSince = ph.sinceMs
                if (ph is com.seniorenlauncher.data.telegram.TgCallPhase.Ended) { endedLocally = c.endedLocally; break }
                delay(500)
            }
        }
        val talked = if (activeSince > 0) (System.currentTimeMillis() - activeSince) / 1000 else 0
        return Outcome(activeSince > 0, talked, seniorHungUp = endedLocally && (activeSince == 0L || talked < TALKED_SECONDS))
    }

    /** Sends an SMS (in parts if long) and waits for the radio's result. True only if every part was sent. */
    private suspend fun sendSmsConfirmed(number: String, text: String): Boolean =
        com.seniorenlauncher.util.SmsSender.sendConfirmed(this, number, text)

    /** Nobody was reached: tell the senior clearly, also over the lock screen. */
    private fun reportFailure(reason: SosFailure) {
        Log.e(tag, "SOS NOT SENT: $reason")
        _status.value = SosStatus.Failed(reason)
        val open = com.seniorenlauncher.util.NavIntents.main(this).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("NAVIGATE_TO", MainActivity.NAV_SOS_FAILED)
        }
        val pi = PendingIntent.getActivity(this, 1002, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, LauncherApp.CH_SOS)
            .setContentTitle(i18n(R.string.sos_not_coming_title))
            .setContentText(i18n(R.string.sos_not_coming_notif))
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java)?.notify(1003, n)
        try { startActivity(open) } catch (e: Exception) { Log.w(tag, "open failure screen", e) }
    }

    private fun updateNotification(title: String, text: String) {
        val n = NotificationCompat.Builder(this, LauncherApp.CH_SOS)
            .setContentTitle(title).setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setOngoing(true).setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM).build()
        getSystemService(NotificationManager::class.java)?.notify(1001, n)
    }

    private fun makeEmergencyCall(phoneNumber: String): Boolean {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return false
        return try {
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(tag, "SOS call failed", e)
            false
        }
    }

    /**
     * Android 14+ refuses a "location" foreground service (SecurityException) when location access is not
     * granted, or not usable right now (SOS started while the app is in the background, e.g. by fall
     * detection or #SOS_NU). The SOS must run anyway: fall back to "special use" only.
     */
    private fun startInForeground(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1001, notification)
            return
        }
        val specialUse = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        if (hasLocationPermission()) {
            try {
                startForeground(1001, notification, specialUse or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                return
            } catch (e: SecurityException) {
                Log.w(tag, "location foreground service refused, SOS goes on without it", e)
            }
        } else Log.w(tag, "no location permission: SOS without location")
        try {
            startForeground(1001, notification, specialUse)
        } catch (e: Exception) {
            // Still try to send the messages: Android may stop the service later, but not before trying.
            Log.e(tag, "foreground service refused", e)
        }
    }

    private fun allowed(permission: String) =
        ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun hasLocationPermission(): Boolean =
        ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /**
     * A fresh fix, waited for at most [LOCATION_WAIT_MS]; without one in time, the last known location if it
     * is recent enough ([LAST_LOCATION_MAX_AGE_MS]); otherwise null (the message goes out without a map link).
     */
    private suspend fun getLocation(): Location? {
        if (!hasLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(this)
        val last = try { client.lastLocation.await() } catch (e: SecurityException) { null }
        val lastAge = last?.let { System.currentTimeMillis() - it.time } ?: Long.MAX_VALUE
        if (last != null && lastAge < 60_000) return last
        val cancel = CancellationTokenSource()
        val fresh = try {
            withTimeoutOrNull(LOCATION_WAIT_MS) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancel.token).await(cancel)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(tag, "current location failed", e)
            null
        } finally {
            cancel.cancel()
        }
        if (fresh != null) return fresh
        return if (last != null && lastAge < LAST_LOCATION_MAX_AGE_MS) {
            Log.w(tag, "no fresh location in ${LOCATION_WAIT_MS / 1000} s, using one ${lastAge / 60_000} min old")
            last
        } else {
            Log.w(tag, "no location in ${LOCATION_WAIT_MS / 1000} s: SOS without a map link")
            null
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
