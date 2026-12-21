package id.dian.musehub.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SessionExpiryTest {
    private val now = TimeUnit.DAYS.toMillis(100)

    @Test
    fun `24 days since activity is still active`() {
        val lastActive = now - TimeUnit.DAYS.toMillis(24)
        assertFalse(SessionExpiry.isExpired(lastActive, now))
    }

    @Test
    fun `26 days since activity is expired`() {
        val lastActive = now - TimeUnit.DAYS.toMillis(26)
        assertTrue(SessionExpiry.isExpired(lastActive, now))
    }

    @Test
    fun `exactly 25 days counts as expired`() {
        val lastActive = now - TimeUnit.DAYS.toMillis(25)
        assertTrue(SessionExpiry.isExpired(lastActive, now))
    }

    @Test
    fun `future activity is not expired`() {
        val lastActive = now + TimeUnit.DAYS.toMillis(1)
        assertFalse(SessionExpiry.isExpired(lastActive, now))
    }
}
