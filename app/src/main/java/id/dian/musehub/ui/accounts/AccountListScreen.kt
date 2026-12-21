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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(
    onAddAccount: () -> Unit,
    onOpenAccount: (Long) -> Unit,
    onOpenHistory: (Long) -> Unit,
    viewModel: AccountListViewModel = viewModel()
) {
    val accounts by viewModel.accounts.collectAsState()
    var renameTarget by remember { mutableStateOf<Account?>(null) }
    var deleteTarget by remember { mutableStateOf<Account?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Muse Hub") }) }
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
                    onOpen = onOpenAccount,
                    onOpenHistory = onOpenHistory,
                    onRename = { renameTarget = it },
                    onDelete = { deleteTarget = it }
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
    onOpen: (Long) -> Unit,
    onOpenHistory: (Long) -> Unit,
    onRename: (Account) -> Unit,
    onDelete: (Account) -> Unit
) {
    LazyColumn(modifier = modifier) {
        items(accounts, key = { it.id }) { account ->
            ListItem(
                headlineContent = { Text(account.label) },
                supportingContent = {
                    Text("Terakhir aktif: ${java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(account.lastActiveAt)}")
                },
                modifier = Modifier.fillMaxWidth().clickableRow { onOpen(account.id) },
                trailingContent = {
                    Row {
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
