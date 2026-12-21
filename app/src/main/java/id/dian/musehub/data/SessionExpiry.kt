package id.dian.musehub.data

import java.util.concurrent.TimeUnit

/**
 * Deteksi kedaluwarsa sesi: sesi muse.ai berumur sekitar 30 hari, jadi
 * dianggap perlu login ulang setelah 25 hari sejak aktivitas terakhir.
 */
object SessionExpiry {
    const val EXPIRY_DAYS = 25L
    private val EXPIRY_MS = TimeUnit.DAYS.toMillis(EXPIRY_DAYS)

    fun isExpired(lastActiveAt: Long, now: Long = System.currentTimeMillis()): Boolean =
        now - lastActiveAt >= EXPIRY_MS
}
