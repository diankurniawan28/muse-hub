package id.dian.musehub.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountRepository

private val repository = AccountRepository()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(onAddAccount: () -> Unit) {
    val accounts by repository.accounts.collectAsState()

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
                    modifier = Modifier.weight(1f)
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
private fun AccountItems(accounts: List<Account>, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier) {
        items(accounts, key = { it.id }) { account ->
            ListItem(
                headlineContent = { Text(account.label) },
                supportingContent = { Text("Terakhir aktif: ${account.lastActiveAt}") }
            )
        }
    }
}
