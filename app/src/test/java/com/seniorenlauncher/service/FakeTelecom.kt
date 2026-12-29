package com.seniorenlauncher.service

import android.net.Uri
import android.telecom.Call
import android.telecom.InCallService
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * Plays Android's phone system for an [InCallService]: calls come in, change and end through the same
 * (hidden) framework classes as on a phone. [asked] is what the app asked it to do, such as "rejectCall 1".
 */
class FakeTelecom(private val service: InCallService) {
    val asked = java.util.concurrent.CopyOnWriteArrayList<String>()
    private val phone: Any
    private val numbers = mutableMapOf<String, String?>()

    init {
        val api = Class.forName("com.android.internal.telecom.IInCallAdapter")
        val proxy = Proxy.newProxyInstance(api.classLoader, arrayOf(api), InvocationHandler { self, m, args ->
            when (m.name) {
                "hashCode" -> System.identityHashCode(self)
                "equals" -> self === args[0]
                "toString" -> "FakeTelecom"
                else -> { asked += "${m.name} ${args?.firstOrNull()}"; null }
            }
        })
        val adapterClass = Class.forName("android.telecom.InCallAdapter")
        val adapter = adapterClass.getDeclaredConstructor(api).apply { isAccessible = true }.newInstance(proxy)
        val phoneClass = Class.forName("android.telecom.Phone")
        phone = phoneClass.getDeclaredConstructor(adapterClass, String::class.java, Int::class.java)
            .apply { isAccessible = true }.newInstance(adapter, "test", 34)
        fun field(name: String) = InCallService::class.java.getDeclaredField(name).apply { isAccessible = true }
        field("mPhone").set(service, phone)
        phoneClass.getMethod("addListener", Class.forName("android.telecom.Phone\$Listener")).invoke(phone, field("mPhoneListener").get(service))
    }

    /** A call appears; [number] null = hidden. */
    fun add(id: String, number: String?, state: Int): Call {
        numbers[id] = number
        phone("internalAddCall", parcel(id, state))
        @Suppress("UNCHECKED_CAST")
        val all = phone.javaClass.getMethod("getCalls").invoke(phone) as List<Call>
        return all.last()
    }

    fun change(id: String, state: Int) = phone("internalUpdateCall", parcel(id, state))

    /** The framework then removes the call by itself, once the app has heard of it. */
    fun end(id: String) = change(id, Call.STATE_DISCONNECTED)

    private fun phone(method: String, parcel: Any) {
        phone.javaClass.getDeclaredMethod(method, parcel.javaClass).apply { isAccessible = true }.invoke(phone, parcel)
    }

    private fun parcel(id: String, state: Int): Any {
        val c = Class.forName("android.telecom.ParcelableCall\$ParcelableCallBuilder")
        val b = c.getDeclaredConstructor().newInstance()
        fun set(name: String, type: Class<*>, value: Any?) = c.getMethod(name, type).invoke(b, value)
        set("setId", String::class.java, id)
        set("setState", Int::class.java, state)
        set("setHandle", Uri::class.java, numbers[id]?.let { Uri.fromParts("tel", it, null) })
        set("setCannedSmsResponses", List::class.java, emptyList<String>())
        set("setChildCallIds", List::class.java, emptyList<String>())
        set("setConferenceableCallIds", List::class.java, emptyList<String>())
        return c.getMethod("createParcelableCall").invoke(b)!!
    }
}
