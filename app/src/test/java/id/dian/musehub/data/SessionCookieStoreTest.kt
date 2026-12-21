package id.dian.musehub.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.crypto.KeyGenerator
import java.nio.file.Files

class SessionCookieStoreTest {

    private fun newStore(): Pair<SessionCookieStore, File> {
        val dir = Files.createTempDirectory("musehub-test").toFile()
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        return SessionCookieStore(dir, AesGcmCipher(key)) to dir
    }

    @Test
    fun `round trip preserves cookies per domain`() {
        val (store, dir) = newStore()
        val cookies = mapOf(
            "muse.ai" to mapOf("hatch_sess" to "abc123", "theme" to "dark"),
            "facebook.com" to mapOf("xs" to "token456")
        )

        store.save(1, cookies)
        val loaded = store.load(1)

        assertEquals(cookies, loaded)
        dir.deleteRecursively()
    }

    @Test
    fun `accounts are isolated from each other`() {
        val (store, dir) = newStore()
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "akun-satu")))
        store.save(2, mapOf("muse.ai" to mapOf("hatch_sess" to "akun-dua")))

        val first = store.load(1)
        val second = store.load(2)

        assertEquals("akun-satu", first["muse.ai"]!!["hatch_sess"])
        assertEquals("akun-dua", second["muse.ai"]!!["hatch_sess"])
        assertTrue(first["muse.ai"]!!["hatch_sess"] != second["muse.ai"]!!["hatch_sess"])
        dir.deleteRecursively()
    }

    @Test
    fun `missing account loads empty map`() {
        val (store, dir) = newStore()
        assertEquals(emptyMap<String, Map<String, String>>(), store.load(999))
        dir.deleteRecursively()
    }

    @Test
    fun `corrupted file loads empty map`() {
        val (store, dir) = newStore()
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "abc")))
        val file = File(dir, "session_1.bin")
        file.writeBytes(file.readBytes().copyOfRange(1, file.length().toInt()))

        assertEquals(emptyMap<String, Map<String, String>>(), store.load(1))
        dir.deleteRecursively()
    }

    @Test
    fun `on disk content is not plaintext`() {
        val (store, dir) = newStore()
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "rahasia-123")))

        val raw = File(dir, "session_1.bin").readBytes().toString(Charsets.ISO_8859_1)
        assertTrue(!raw.contains("rahasia-123"))
        assertTrue(!raw.contains("hatch_sess"))
        dir.deleteRecursively()
    }

    @Test
    fun `delete removes the session file`() {
        val (store, dir) = newStore()
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "abc")))
        store.delete(1)

        assertEquals(emptyMap<String, Map<String, String>>(), store.load(1))
        assertTrue(!File(dir, "session_1.bin").exists())
        dir.deleteRecursively()
    }

    @Test
    fun `accountIds lists saved accounts sorted`() {
        val (store, dir) = newStore()
        store.save(3, emptyMap())
        store.save(1, emptyMap())
        store.save(2, emptyMap())

        assertEquals(listOf(1L, 2L, 3L), store.accountIds())
        dir.deleteRecursively()
    }

    @Test
    fun `save overwrites previous session`() {
        val (store, dir) = newStore()
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "lama")))
        store.save(1, mapOf("muse.ai" to mapOf("hatch_sess" to "baru")))

        assertEquals("baru", store.load(1)["muse.ai"]!!["hatch_sess"])
        dir.deleteRecursively()
    }
}
