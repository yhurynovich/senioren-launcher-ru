package com.seniorenlauncher.phonetest

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Instrumentation
import android.app.UiAutomation
import android.graphics.Rect
import android.net.LocalServerSocket
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Reads the screen and presses buttons for the computer: one JSON request per line on the local socket
 * [SOCKET], one JSON answer per line. Buttons are pressed through accessibility actions, because Xiaomi
 * phones refuse taps that come from ADB.
 *
 * Who may connect: only ADB (other apps on the phone are refused), and only the computer that holds the private
 * key belonging to [BuildConfig.PUBLIC_KEY]. It has to sign a new random challenge for every connection. The app
 * stops when that connection ends, or when nobody has signed in within [SIGN_IN_MS].
 */
class Driver : Instrumentation() {
    private lateinit var ui: UiAutomation
    private var nodes: List<AccessibilityNodeInfo> = emptyList()
    private var screenOn: PowerManager.WakeLock? = null

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        super.onStart()
        ui = getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        ui.serviceInfo = ui.serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        val server = LocalServerSocket(SOCKET)
        val signedIn = AtomicBoolean(false)
        thread(isDaemon = true) {
            Thread.sleep(SIGN_IN_MS)
            if (!signedIn.get()) Process.killProcess(Process.myPid())
        }
        while (!signedIn.get()) {
            server.accept().use { client ->
                if (client.peerCredentials.uid != Process.SHELL_UID && client.peerCredentials.uid != 0) return@use
                val input = client.inputStream.bufferedReader()
                val send = { o: JSONObject -> client.outputStream.run { write((o.toString() + "\n").toByteArray()); flush() } }
                client.soTimeout = 5000
                val ok = try { isOurComputer(input, send) } catch (e: Exception) { false }
                if (!ok) {
                    Log.w(TAG, "connection refused: wrong or no key")
                    return@use
                }
                signedIn.set(true)
                client.soTimeout = 0
                try {
                    serve(input, send)
                } catch (e: IOException) {
                    Log.i(TAG, "connection lost: ${e.message}")
                }
            }
        }
        server.close()
        screenOn?.release()
        finish(0, Bundle())
    }

    /** Sends a random challenge and checks that the answer is signed with the private key. */
    private fun isOurComputer(input: BufferedReader, send: (JSONObject) -> Unit): Boolean {
        if (BuildConfig.PUBLIC_KEY.isEmpty()) return false
        val challenge = ByteArray(32).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        send(JSONObject().put("challenge", challenge))
        val signature = Base64.decode(JSONObject(input.readLine() ?: return false).getString("signature"), Base64.DEFAULT)
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.decode(BuildConfig.PUBLIC_KEY, Base64.DEFAULT)))
        val ok = Signature.getInstance("SHA256withECDSA").run {
            initVerify(key)
            update("$PURPOSE:$challenge".toByteArray())
            verify(signature)
        }
        if (ok) send(done(true))
        return ok
    }

    /** Answers requests until "quit" or the end of the connection. */
    private fun serve(input: BufferedReader, send: (JSONObject) -> Unit) {
        while (true) {
            val line = input.readLine() ?: return
            var quit = false
            send(try {
                val request = JSONObject(line)
                quit = request.getString("do") == "quit"
                handle(request)
            } catch (e: Exception) {
                JSONObject().put("error", e.toString())
            })
            if (quit) return
        }
    }

    private fun handle(r: JSONObject): JSONObject = when (val what = r.getString("do")) {
        "dump" -> dump()
        "act" -> done(act(nodes[r.getInt("node")], r.getString("action"), r.optString("text")))
        "tap" -> done(tap(r.getInt("x").toFloat(), r.getInt("y").toFloat()))
        "global" -> done(ui.performGlobalAction(r.getInt("action")))
        "wake" -> { wake(); done(true) }
        "quit" -> done(true)
        else -> throw IllegalArgumentException("unknown request $what")
    }

    private fun done(ok: Boolean) = JSONObject().put("ok", ok)

    /** Everything on the screen, window by window, topmost window first. The numbers are used by "act". */
    private fun dump(): JSONObject {
        // Setting the service info again empties Android's cache; without it, screens that have closed are still reported.
        ui.serviceInfo = ui.serviceInfo
        val found = mutableListOf<AccessibilityNodeInfo>()
        val list = JSONArray()
        fun visit(n: AccessibilityNodeInfo?, window: Int) {
            if (n == null || !n.isVisibleToUser) return
            val b = Rect().also { n.getBoundsInScreen(it) }
            list.put(JSONObject()
                .put("n", found.size).put("w", window).put("pkg", n.packageName ?: "").put("cls", n.className ?: "")
                .put("text", n.text ?: "").put("desc", n.contentDescription ?: "").put("id", n.viewIdResourceName ?: "")
                .put("click", n.isClickable).put("scroll", n.isScrollable).put("edit", n.isEditable)
                .put("actions", JSONArray(n.actionList.map { it.id }))
                .put("range", n.rangeInfo?.let { JSONArray(listOf(it.min, it.max, it.current)) })
                .put("switch", n.isCheckable).put("on", n.isChecked).put("enabled", n.isEnabled)
                .put("box", JSONArray(listOf(b.left, b.top, b.right, b.bottom))))
            found += n
            for (i in 0 until n.childCount) visit(n.getChild(i), window)
        }
        ui.windows.forEachIndexed { i, w -> visit(w.root, i) }
        nodes = found
        return JSONObject().put("ok", true).put("nodes", list)
    }

    private fun act(node: AccessibilityNodeInfo, action: String, text: String): Boolean {
        fun upTo(test: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo =
            generateSequence(node) { it.parent }.firstOrNull(test) ?: throw IllegalStateException("nothing here can do $action")
        return when (action) {
            "click" -> upTo { it.isClickable }.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            "long" -> upTo { it.isLongClickable }.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)
            "forward" -> upTo { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            "backward" -> upTo { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            "text" -> node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,
                Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) })
            "progress" -> node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id,
                Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, text.toFloat()) })
            // Any other action by its Android number, on the first element that offers it.
            else -> {
                val id = action.toInt()
                upTo { n -> n.actionList.any { it.id == id } }.performAction(id)
            }
        }
    }

    /** A real touch. Xiaomi phones may refuse it. */
    private fun tap(x: Float, y: Float): Boolean {
        val down = SystemClock.uptimeMillis()
        return listOf(MotionEvent.ACTION_DOWN to down, MotionEvent.ACTION_UP to down + 60).all { (what, at) ->
            val e = MotionEvent.obtain(down, at, what, x, y, 0).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
            ui.injectInputEvent(e, true).also { e.recycle() }
        }
    }

    /** Switches the screen on and keeps it on until "quit". */
    @Suppress("DEPRECATION")
    private fun wake() {
        screenOn?.release()
        screenOn = targetContext.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "phonetest:screen")
            .apply { setReferenceCounted(false); acquire(MAX_RUN_MS) }
    }

    private companion object {
        const val TAG = "PhoneTest"
        const val SOCKET = "phonetest"
        /** Signed together with the challenge, so a signature can't be used for anything else. */
        const val PURPOSE = "senioren-phonetest-1"
        const val SIGN_IN_MS = 30_000L
        const val MAX_RUN_MS = 60 * 60 * 1000L
    }
}
