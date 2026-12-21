package id.dian.musehub.data

/**
 * Menyimpan cookie sesi per akun (muse.ai + domain login Meta).
 * M0: stub in-memory. M1: diganti EncryptedFile (Android Keystore), format JSON.
 */
class SessionCookieStore {
    private val store = mutableMapOf<Long, MutableMap<String, Map<String, String>>>()

    fun save(accountId: Long, domain: String, cookies: Map<String, String>) {
        store.getOrPut(accountId) { mutableMapOf() }[domain] = cookies.toMap()
    }

    fun load(accountId: Long, domain: String): Map<String, String> =
        store[accountId]?.get(domain) ?: emptyMap()

    fun clear(accountId: Long) {
        store.remove(accountId)
    }
}
