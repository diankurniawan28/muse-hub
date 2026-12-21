package id.dian.musehub.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountPickerTest {

    private fun account(id: Long, lastActiveAt: Long) = Account(
        id = id,
        label = "Akun $id",
        createdAt = 0L,
        lastActiveAt = lastActiveAt
    )

    @Test
    fun `no accounts returns null`() {
        assertNull(AccountPicker.pickLru(emptyList(), setOf(1L, 2L)))
    }

    @Test
    fun `no sessions returns null`() {
        val accounts = listOf(account(1L, 100L), account(2L, 200L))
        assertNull(AccountPicker.pickLru(accounts, emptySet()))
    }

    @Test
    fun `single account with session returns it`() {
        val accounts = listOf(account(1L, 100L))
        assertEquals(1L, AccountPicker.pickLru(accounts, setOf(1L))?.id)
    }

    @Test
    fun `multiple accounts picks least recently used`() {
        val accounts = listOf(
            account(1L, 300L),
            account(2L, 100L),
            account(3L, 200L)
        )
        assertEquals(2L, AccountPicker.pickLru(accounts, setOf(1L, 2L, 3L))?.id)
    }

    @Test
    fun `account without session is excluded`() {
        val accounts = listOf(
            account(1L, 100L),
            account(2L, 300L)
        )
        assertEquals(2L, AccountPicker.pickLru(accounts, setOf(2L))?.id)
    }

    @Test
    fun `tie on lastActiveAt picks first in list`() {
        val accounts = listOf(
            account(1L, 100L),
            account(2L, 100L)
        )
        assertEquals(1L, AccountPicker.pickLru(accounts, setOf(1L, 2L))?.id)
    }
}
