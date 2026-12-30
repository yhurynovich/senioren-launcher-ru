package com.seniorenlauncher.remote

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The same test in Senioren Launcher and the Nanny: both must agree with the fixed example, made with another program. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PairCryptoTest {
    private fun b(s: String) = PairCrypto.decode(s)!!
    private val nannyPrivate = b("MIGHAgEAMBMGByqGSM49AgEGCCqGSM49AwEHBG0wawIBAQQg03tut4Z8BlKdVd_j2LtnJHE_k8eAk0iag6iJNADhzRihRANCAAT1S4zDasPsakLgBLL8ISwih5Djwbrcx-UsGD7Hephe2MglIZ0wUf-oGOSDYSsSfObtwrqkgZ5KmQEpPxNs-V4f")
    private val nannyPublic = b("9UuMw2rD7GpC4ASy_CEsIoeQ48G63MflLBg-x3qYXtjIJSGdMFH_qBjkg2ErEnzm7cK6pIGeSpkBKT8TbPleHw")
    private val launcherPrivate = b("MIGHAgEAMBMGByqGSM49AgEGCCqGSM49AwEHBG0wawIBAQQgLw4Cl88AyPFHeuk3AtBPFdSAFSJ_CCiUJuW26fiijhGhRANCAATDI-JRt-1ZbG2U9pg2i2WXTedeON2hZ1AEO6s7ZiG3hdtGThx6A38_NSp2Iysnwt-lTUdjfHV3LKaX4-9aJeuJ")
    private val launcherPublic = b("wyPiUbftWWxtlPaYNotll03nXjjdoWdQBDurO2Yht4XbRk4cegN_PzUqdiMrJ8LfpU1HY3x1dyyml-PvWiXriQ")
    private val sealed = "#ENC Acz2JuwAAQIDBAUGBwgJCgsrw86WJ-5UvXqv7rThUnGBMCUku6aQfwk0gKeiW4RjXYYjiecafSy0scb71iMdY4I"

    @Test fun theFixedExample() {
        val nanny = PairCrypto.agree(nannyPrivate, launcherPublic, nannyPublic, launcherPublic)!!
        val launcher = PairCrypto.agree(launcherPrivate, nannyPublic, nannyPublic, launcherPublic)!!
        for (k in listOf(nanny, launcher)) {
            assertEquals("ccf626ec", k.id)
            assertEquals("0867 5679 9058 3886 7098", k.code)
        }
        assertArrayEquals(nanny.toLauncher, launcher.toLauncher)
        assertArrayEquals(nanny.toNanny, launcher.toNanny)
        val opened = PairCrypto.open(launcher.toLauncher, PairCrypto.sealedPayload(sealed)!!)!!
        assertEquals("#4826 #BERICHT Été ☀", opened.text)
        assertEquals(1767225600000, opened.number)
        val nonce = ByteArray(12) { it.toByte() }
        assertEquals(sealed, PairCrypto.sealedMessage(PairCrypto.seal(nanny.toLauncher, nanny.id, 1767225600000, "#4826 #BERICHT Été ☀", nonce)))
    }

    @Test fun nothingChangedGetsThrough() {
        val k = PairCrypto.agree(nannyPrivate, launcherPublic, nannyPublic, launcherPublic)!!
        val good = PairCrypto.seal(k.toLauncher, k.id, 5, "#STATUS")
        assertNotNull(PairCrypto.open(k.toLauncher, good))
        for (i in good.indices) {
            val bad = good.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertNull("byte $i", PairCrypto.open(k.toLauncher, bad))
        }
        for (n in good.indices) assertNull("cut to $n", PairCrypto.open(k.toLauncher, good.copyOf(n)))
        assertNull("a command is no reply", PairCrypto.open(k.toNanny, good))
    }

    @Test fun keysThatAreNoKeys() {
        for (bad in listOf(ByteArray(64), ByteArray(64) { 1 }, ByteArray(10), ByteArray(64) { -1 }, launcherPublic.copyOf().also { it[63]++ }))
            assertNull(PairCrypto.agree(nannyPrivate, bad, nannyPublic, bad))
    }

    /** x and y are always 32 bytes, also when a number happens to be short (1 in 256). */
    @Test fun everyNewKeyWorks() = repeat(300) {
        val own = PairCrypto.newKeyPair()
        assertEquals(PairCrypto.PUBLIC_SIZE, own.publicKey.size)
        assertEquals(
            PairCrypto.agree(own.privateKey, launcherPublic, own.publicKey, launcherPublic)!!.code,
            PairCrypto.agree(launcherPrivate, own.publicKey, own.publicKey, launcherPublic)!!.code)
    }

    @Test fun aNumberCountsOnce() {
        val r = PairCrypto.Received()
        assertTrue(r.accept(10)); assertFalse(r.accept(10))
        assertTrue("arrived later", r.accept(9))
        for (n in 100L..200L) assertTrue(r.accept(n))
        assertFalse("too old to know", r.accept(11)); assertFalse(r.accept(150)); assertFalse(r.accept(0))
        assertFalse("kept across a restart", PairCrypto.Received(r.numbers()).accept(200))
        assertEquals(1001, PairCrypto.nextNumber(1000, now = 5))
        assertEquals(5000, PairCrypto.nextNumber(1000, now = 5000))
    }

    @Test fun whichMessagesAreForTheApps() {
        for (s in listOf("#KEY", " #KEY ", PairCrypto.keyMessage(launcherPublic), sealed, "Sionro Remote:\n$sealed".removePrefix("Sionro Remote:"))) assertTrue(s, PairCrypto.isMine(s))
        for (s in listOf("#KEYBOARD", "#KEY 123", "KEY", "#ENC", "#ENC hello", "#STATUS", "#PIN 1234", "$sealed #STATUS")) assertFalse(s, PairCrypto.isMine(s))
        assertTrue("one SMS each", PairCrypto.keyMessage(ByteArray(64 + 45)).length <= 160 && "Sionro Remote:\n${PairCrypto.keyMessage(launcherPublic)}".length <= 160)
    }
}
