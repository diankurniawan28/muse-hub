package id.dian.musehub.ui.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.dian.musehub.data.Account
import id.dian.musehub.data.SessionExpiry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(
    onAddAccount: () -> Unit,
    onOpenAccount: (Long) -> Unit,
    onOpenHistory: (Long) -> Unit,
    onReloginAccount: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: AccountListViewModel = viewModel()
) {
    val accounts by viewModel.accounts.collectAsState()
    var renameTarget by remember { mutableStateOf<Account?>(null) }
    var deleteTarget by remember { mutableStateOf<Account?>(null) }
    var quotaTarget by remember { mutableStateOf<Account?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Muse Hub") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (accounts.isEmpty()) {
                EmptyAccountList(
                    modifier = Modifier.weight(1f),
                    onAddAccount = onAddAccount
                )
            } else {
                AccountItems(
                    accounts = accounts,
                    modifier = Modifier.weight(1f),
                    hasSession = { viewModel.hasSession(it) },
                    onOpen = onOpenAccount,
                    onOpenHistory = onOpenHistory,
                    onRelogin = onReloginAccount,
                    onRename = { renameTarget = it },
                    onDelete = { deleteTarget = it },
                    onEditQuota = { quotaTarget = it }
                )
            }
            Button(
                onClick = onAddAccount,
                modifier = Modifier.padding(24.dp)
            ) {
                Text("Tambah akun")
            }
        }
    }

    renameTarget?.let { account ->
        RenameDialog(
            current = account.label,
            onDismiss = { renameTarget = null },
            onConfirm = { newLabel ->
                viewModel.rename(account.id, newLabel)
                renameTarget = null
            }
        )
    }

    quotaTarget?.let { account ->
        QuotaDialog(
            current = account.quotaNote,
            onDismiss = { quotaTarget = null },
            onConfirm = { note ->
                viewModel.setQuotaNote(account.id, note)
                quotaTarget = null
            }
        )
    }

    deleteTarget?.let { account ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus akun?") },
            text = { Text("\"${account.label}\" dan sesi tersimpannya akan dihapus dari perangkat.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(account.id)
                    deleteTarget = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun EmptyAccountList(modifier: Modifier = Modifier, onAddAccount: () -> Unit) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Belum ada akun", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tambahkan akun muse.ai untuk mulai",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAddAccount) { Text("Tambah akun") }
    }
}

@Composable
private fun AccountItems(
    accounts: List<Account>,
    modifier: Modifier = Modifier,
    hasSession: (Long) -> Boolean,
    onOpen: (Long) -> Unit,
    onOpenHistory: (Long) -> Unit,
    onRelogin: (Long) -> Unit,
    onRename: (Account) -> Unit,
    onDelete: (Account) -> Unit,
    onEditQuota: (Account) -> Unit
) {
    LazyColumn(modifier = modifier) {
        items(accounts, key = { it.id }) { account ->
            val expired = SessionExpiry.isExpired(account.lastActiveAt)
            val sessionOk = hasSession(account.id) && !expired
            ListItem(
                headlineContent = { Text(account.label) },
                supportingContent = {
                    Column {
                        Text("Terakhir aktif: ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(account.lastActiveAt)}")
                        Text(
                            if (sessionOk) "Sesi aktif" else "Perlu login ulang",
                            color = if (sessionOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        if (account.quotaNote.isNotBlank()) {
                            Text("Kuota: ${account.quotaNote}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().clickableRow {
                    if (sessionOk) onOpen(account.id) else onRelogin(account.id)
                },
                trailingContent = {
                    Row {
                        IconButton(onClick = { onEditQuota(account) }) {
                            Icon(Icons.Filled.Info, contentDescription = "Kuota")
                        }
                        IconButton(onClick = { onOpenHistory(account.id) }) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Riwayat")
                        }
                        IconButton(onClick = { onRename(account) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Ganti nama")
                        }
                        IconButton(onClick = { onDelete(account) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                        }
                    }
                }
            )
        }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.then(Modifier.composed { clickable(onClick = onClick) })

@Composable
private fun QuotaDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catatan kuota") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Sisa kuota, mis. 3/10 atau habis") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun RenameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti nama akun") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Nama akun") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
