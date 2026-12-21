package id.dian.musehub.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Cookie sesi per akun: JSON {domain: {nama: nilai}} yang dienkripsi sebelum ditulis
 * ke filesDir/session_<accountId>.bin. Kunci di AndroidKeyStore (lihat SessionCipher).
 * Cookie tidak pernah ditulis ke log.
 */
class SessionCookieStore(
    private val directory: File,
    private val cipher: SessionCipher
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun save(accountId: Long, cookies: Map<String, Map<String, String>>) {
        directory.mkdirs()
        val plain = json.encodeToString(cookies)
        fileFor(accountId).writeBytes(cipher.encrypt(plain.toByteArray(Charsets.UTF_8)))
    }

    @Synchronized
    fun load(accountId: Long): Map<String, Map<String, String>> {
        val file = fileFor(accountId)
        if (!file.exists()) return emptyMap()
        return try {
            val plain = cipher.decrypt(file.readBytes()).toString(Charsets.UTF_8)
            json.decodeFromString<Map<String, Map<String, String>>>(plain)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    @Synchronized
    fun delete(accountId: Long) {
        fileFor(accountId).delete()
    }

    @Synchronized
    fun clearAllSessions() {
        directory.listFiles { file -> file.name.startsWith(FILE_PREFIX) }?.forEach { it.delete() }
    }

    @Synchronized
    fun accountIds(): List<Long> =
        directory.listFiles { file -> file.name.startsWith(FILE_PREFIX) }
            ?.mapNotNull { it.name.removePrefix(FILE_PREFIX).removeSuffix(FILE_SUFFIX).toLongOrNull() }
            ?.sorted()
            ?: emptyList()

    private fun fileFor(accountId: Long) = File(directory, "$FILE_PREFIX$accountId$FILE_SUFFIX")

    private companion object {
        const val FILE_PREFIX = "session_"
        const val FILE_SUFFIX = ".bin"
    }
}
