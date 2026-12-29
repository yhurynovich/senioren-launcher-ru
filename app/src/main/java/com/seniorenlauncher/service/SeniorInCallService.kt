package com.seniorenlauncher.service

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.InCallService
import android.util.Log
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.util.CallFilter
import com.seniorenlauncher.util.EmergencyAudio
import com.seniorenlauncher.util.PhoneMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SeniorInCallService : InCallService() {

    companion object {
        private const val TAG = "SeniorInCallService"
        
        private val _currentCall = MutableStateFlow<Call?>(null)
        val currentCall: StateFlow<Call?> = _currentCall
        
        private val _callState = MutableStateFlow<Int>(Call.STATE_CONNECTING)
        val callState: StateFlow<Int> = _callState
        
        private val _audioState = MutableStateFlow<CallAudioState?>(null)
        val audioState: StateFlow<CallAudioState?> = _audioState
        
        private var instance: SeniorInCallService? = null

        private val _lastCallEnd = MutableStateFlow<CallEnd?>(null)
        /** Used by SOS to decide whether someone answered and who hung up. */
        val lastCallEnd: StateFlow<CallEnd?> = _lastCallEnd

        private var forceSpeakerOnNextCall = false

        fun setForceSpeaker(enabled: Boolean) {
            forceSpeakerOnNextCall = enabled
            Log.d(TAG, "Force speaker set to: $enabled")
        }

        fun acceptCall() {
            val call = _currentCall.value
            if (call != null && call.state == Call.STATE_RINGING) {
                call.answer(0)
            }
        }

        fun endCall() {
            val call = _currentCall.value
            if (call != null) {
                if (call.state == Call.STATE_RINGING) {
                    call.reject(false, null)
                } else {
                    call.disconnect()
                }
            }
        }
        
        fun toggleSpeaker() {
            val currentAudio = _audioState.value ?: return
            val newRoute = if (currentAudio.route == CallAudioState.ROUTE_SPEAKER) {
                CallAudioState.ROUTE_WIRED_OR_EARPIECE
            } else {
                CallAudioState.ROUTE_SPEAKER
            }
            instance?.setAudioRoute(newRoute)
        }
    }

    private val calls = CallTracker<Call>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Shows the call that matters now; with none left the call screen closes. */
    private fun publish() {
        _callState.value = calls.state
        _currentCall.value = calls.current
    }

    private fun causeOf(call: Call) = call.details?.disconnectCause?.code ?: DisconnectCause.UNKNOWN

    private fun update(call: Call, state: Int) {
        calls.update(call, state) { causeOf(call) }?.let { end ->
            _lastCallEnd.value = end
            Log.d(TAG, "Call ended: answered=${end.answered} cause=${end.cause}")
        }
    }

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            Log.d(TAG, "Call state changed: $state")
            update(call, state)
            if (state == Call.STATE_ACTIVE && forceSpeakerOnNextCall) {
                Log.d(TAG, "Call active, forcing speaker route")
                setAudioRoute(CallAudioState.ROUTE_SPEAKER)
                forceSpeakerOnNextCall = false
            }
            publish()
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        // The filter is for callers only: a number the senior dials always gets its call screen.
        val incoming = call.state == Call.STATE_RINGING
        Log.d(TAG, "Call added: ${PhoneMatch.mask(number)} incoming=$incoming")
        if (!incoming) { show(call); return }

        // "Keep the ring volume": an incoming call must be heard, also when the volume was just turned down.
        com.seniorenlauncher.util.VolumeGuard.beforeRinging(this)
        scope.launch {
            val verdict = try {
                withContext(Dispatchers.IO) { check(number) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caller check failed, letting the call through", e)
                CallFilter.Verdict.RING
            }
            if (verdict == CallFilter.Verdict.RING) { show(call); return@launch }
            Log.i(TAG, "Rejecting ${PhoneMatch.mask(number)}: $verdict")
            call.reject(false, null)
        }
    }

    private suspend fun check(number: String): CallFilter.Verdict {
        val db = LauncherApp.instance.database
        val settings = LauncherApp.instance.settingsRepository.settingsFlow.first()
        val iso = PhoneMatch.countryIso(this)
        return CallFilter.decide(
            number = number,
            filterOn = settings.scamProtectionEnabled,
            emergency = EmergencyAudio.isActive(this),
            blocked = db.blockedDao().getAllSync().map { it.phoneNumber },
            iso = iso,
            isKnown = { CallFilter.isKnown(this, number, db.contactDao().getAllSync().map { it.phoneNumber }, iso) }
        )
    }

    private fun show(call: Call) {
        // The caller may have hung up while the number was checked.
        if (call.state == Call.STATE_DISCONNECTED || !getCalls().contains(call)) {
            _lastCallEnd.value = CallEnd(false, 0, causeOf(call), System.currentTimeMillis())
            return
        }
        call.registerCallback(callCallback)
        instance = this
        _audioState.value = callAudioState
        calls.add(call, call.state)
        publish()
        try {
            startActivity(com.seniorenlauncher.util.NavIntents.main(this).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("NAVIGATE_TO", "incoming_call")
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start call UI", e)
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call removed")
        call.unregisterCallback(callCallback)
        update(call, Call.STATE_DISCONNECTED) // normally known already from the callback
        if (!calls.remove(call)) return // rejected by the filter: it was never on screen
        publish()
        // The call that was waiting goes on by itself: the senior has no "resume" button.
        calls.current?.takeIf { it.state == Call.STATE_HOLDING }?.unhold()
        if (calls.isEmpty) instance = null
    }

    override fun onDestroy() {
        scope.cancel()
        if (!calls.isEmpty) { calls.clear(); publish() }
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        _audioState.value = audioState
    }
}
