package com.seniorenlauncher.remote

import android.util.Base64
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECFieldFp
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The encryption between Senioren Launcher and the Nanny app. THIS FILE IS THE SAME IN BOTH APPS (only the package
 * differs), and both test it against the same fixed example: change them together.
 *
 * Connecting, once, by SMS or Telegram; every message is a command or a reply like any other:
 * 1. Nanny    -> launcher: `#KEY`
 * 2. launcher -> Nanny:    `#KEY <launcher's public key>`
 * 3. Nanny    -> launcher: `#KEY <Nanny's public key><the helper PIN, sealed>`
 * 4. launcher -> Nanny:    `#ENC <"#KEY OK", sealed>` when the PIN is right.
 * From then on: `#ENC <command or reply, sealed>`.
 *
 * P-256 ECDH, HKDF-SHA256 and AES-256-GCM, with a key for each direction. A sealed message holds a number that only
 * goes up, so an old message can't be sent again. The PIN stays needed inside: the key alone changes nothing.
 * Someone who can fake a sender but not read the messages gets nowhere. Someone who can also hold back and replace
 * messages while the two connect could sit in between: the security code is then not the same on both phones.
 */
object PairCrypto {
    /** `#KEY`, alone or with base64url. */
    private val KEY_MESSAGE = Regex("^#KEY(?:\\s+([A-Za-z0-9_-]{20,}))?$")
    private val SEALED_MESSAGE = Regex("^#ENC\\s+([A-Za-z0-9_-]{40,})$")
    const val CONFIRMED = "#KEY OK"
    /** The launcher doesn't know the connection a message was sealed with. */
    const val UNKNOWN = "#KEY ?"

    const val PUBLIC_SIZE = 64
    private const val VERSION: Byte = 1
    private const val ID_SIZE = 4
    private const val NONCE_SIZE = 12
    private const val TAG_BITS = 128
    private val random = SecureRandom()

    /** What both sides know after connecting. [id] says which connection a message belongs to; [code] is compared by eye. */
    class Keys(val id: String, val toLauncher: ByteArray, val toNanny: ByteArray, val code: String)

    /** A key pair of one side: the private key as PKCS#8, the public one as x and y (32 bytes each). */
    class Own(val privateKey: ByteArray, val publicKey: ByteArray)

    class Opened(val number: Long, val text: String)

    // ---- the shape of the messages

    /** A message of the encryption itself, not a command for people. */
    fun isMine(text: String): Boolean = text.trim().let { KEY_MESSAGE.matches(it) || SEALED_MESSAGE.matches(it) }
    /** Null when this is no `#KEY` message; empty for `#KEY` alone. */
    fun keyPayload(text: String): ByteArray? = KEY_MESSAGE.find(text.trim())?.let { m -> decode(m.groupValues[1]) }
    fun keyMessage(payload: ByteArray = ByteArray(0)): String = if (payload.isEmpty()) "#KEY" else "#KEY " + encode(payload)
    fun isSealed(text: String): Boolean = SEALED_MESSAGE.matches(text.trim())
    fun sealedPayload(text: String): ByteArray? = SEALED_MESSAGE.find(text.trim())?.let { m -> decode(m.groupValues[1]) }
    fun sealedMessage(payload: ByteArray): String = "#ENC " + encode(payload)

    fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    fun decode(text: String): ByteArray? = try { Base64.decode(text, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING) } catch (_: IllegalArgumentException) { null }

    // ---- connecting

    fun newKeyPair(): Own {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1"), random) }.generateKeyPair()
        return Own(pair.private.encoded, raw((pair.public as ECPublicKey).w))
    }

    /** The shared keys, or null when [theirPublic] is not a point on the curve. The result is the same on both sides. */
    fun agree(myPrivate: ByteArray, theirPublic: ByteArray, nannyPublic: ByteArray, launcherPublic: ByteArray): Keys? {
        val point = point(theirPublic) ?: return null
        val factory = KeyFactory.getInstance("EC")
        val private: PrivateKey = factory.generatePrivate(PKCS8EncodedKeySpec(myPrivate))
        val shared = KeyAgreement.getInstance("ECDH").run {
            init(private)
            doPhase(factory.generatePublic(ECPublicKeySpec(point, curve)), true)
            generateSecret()
        }
        val salt = MessageDigest.getInstance("SHA-256").digest("SeniorenLauncher pair v1".toByteArray() + nannyPublic + launcherPublic)
        val master = hmac(salt, shared)
        fun derive(what: String) = hmac(master, what.toByteArray() + 1) // HKDF-Expand, one block
        val digits = BigInteger(1, derive("code")).mod(BigInteger.TEN.pow(20)).toString().padStart(20, '0')
        return Keys(hex(derive("id").copyOf(ID_SIZE)), derive("to launcher"), derive("to nanny"), digits.chunked(4).joinToString(" "))
    }

    // ---- sealing

    fun seal(key: ByteArray, id: String, number: Long, text: String, nonce: ByteArray = ByteArray(NONCE_SIZE).also(random::nextBytes)): ByteArray {
        val head = byteArrayOf(VERSION) + unhex(id)
        val plain = ByteBuffer.allocate(8).putLong(number).array() + text.toByteArray()
        return head + nonce + cipher(Cipher.ENCRYPT_MODE, key, nonce, head).doFinal(plain)
    }

    /** Which connection a sealed message says it belongs to; null when it can't be one. */
    fun idOf(sealed: ByteArray): String? =
        if (sealed.size < 1 + ID_SIZE + NONCE_SIZE + 8 + TAG_BITS / 8 || sealed[0] != VERSION) null else hex(sealed.copyOfRange(1, 1 + ID_SIZE))

    /** Null when it was not sealed with [key], or was changed on the way. */
    fun open(key: ByteArray, sealed: ByteArray): Opened? {
        if (idOf(sealed) == null) return null
        val head = sealed.copyOf(1 + ID_SIZE)
        val nonce = sealed.copyOfRange(head.size, head.size + NONCE_SIZE)
        val plain = try {
            cipher(Cipher.DECRYPT_MODE, key, nonce, head).doFinal(sealed, head.size + NONCE_SIZE, sealed.size - head.size - NONCE_SIZE)
        } catch (_: java.security.GeneralSecurityException) { return null }
        return Opened(ByteBuffer.wrap(plain, 0, 8).long, String(plain, 8, plain.size - 8, Charsets.UTF_8))
    }

    /**
     * The numbers already received, so that no message counts twice. They may arrive in another order; one that is
     * older than all [KEEP] remembered ones is refused.
     */
    class Received(numbers: Collection<Long> = emptyList()) {
        private val seen = java.util.TreeSet(numbers)
        fun accept(number: Long): Boolean {
            if (number <= 0 || number in seen || (seen.size >= KEEP && number < seen.first())) return false
            seen.add(number)
            while (seen.size > KEEP) seen.pollFirst()
            return true
        }
        fun numbers(): List<Long> = seen.toList()
        private companion object { const val KEEP = 64 }
    }

    /** The number for the next message: the time, but always higher than the last one. */
    fun nextNumber(last: Long, now: Long = System.currentTimeMillis()): Long = maxOf(last + 1, now)

    // ---- the parts

    private fun cipher(mode: Int, key: ByteArray, nonce: ByteArray, head: ByteArray) = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        updateAAD(head)
    }

    private fun hmac(key: ByteArray, data: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(data) }

    private val curve: ECParameterSpec by lazy {
        (KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair().public as ECPublicKey).params
    }

    /** Checked here, not left to the phone's own library: a point off the curve could give the private key away. */
    private fun point(raw: ByteArray): ECPoint? {
        if (raw.size != PUBLIC_SIZE) return null
        val x = BigInteger(1, raw.copyOf(32))
        val y = BigInteger(1, raw.copyOfRange(32, 64))
        val p = (curve.curve.field as ECFieldFp).p
        if (x >= p || y >= p) return null
        return if (y.modPow(BigInteger.valueOf(2), p) == (x.pow(3) + curve.curve.a * x + curve.curve.b).mod(p)) ECPoint(x, y) else null
    }

    private fun raw(p: ECPoint) = fixed(p.affineX) + fixed(p.affineY)
    private fun fixed(n: BigInteger): ByteArray = n.toByteArray().let { b -> if (b.size > 32) b.copyOfRange(b.size - 32, b.size) else ByteArray(32 - b.size) + b }
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
    private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
}
