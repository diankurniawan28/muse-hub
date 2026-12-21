package id.dian.musehub.ui.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.dian.musehub.data.TaskStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskId: Long,
    onBack: () -> Unit,
    onOpenInWebView: (Long, Long) -> Unit,
    viewModel: TaskDetailViewModel = viewModel(
        key = "task_$taskId",
        factory = taskDetailFactory(taskId)
    )) {
    val task by viewModel.task.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    var showReassign by remember { mutableStateOf(false) }
    var showFail by remember { mutableStateOf(false) }

    val currentTask = task ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail tugas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Prompt", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(currentTask.prompt, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))

            val account = accounts.find { it.id == currentTask.targetAccountId }
            Text("Akun", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                account?.label ?: "Belum dipilih (auto gagal: tidak ada sesi aktif)",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(16.dp))

            Text("Status", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(currentTask.status, style = MaterialTheme.typography.bodyLarge)
            if (currentTask.resultNote.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(currentTask.resultNote, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(24.dp))

            if (currentTask.status == TaskStatus.QUEUED || currentTask.status == TaskStatus.READY) {
                val targetId = currentTask.targetAccountId
                if (targetId != null && viewModel.hasSession(targetId)) {
                    Button(
                        onClick = { onOpenInWebView(currentTask.id, targetId) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Buka di WebView") }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Prompt disalin ke clipboard. Di WebView, tekan tombol Tempel untuk memasukkan prompt, lalu kirim manual dari muse.ai.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        "Akun ini belum punya sesi aktif. Buka akun dari daftar akun untuk login dulu.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showReassign = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pindahkan ke akun lain") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showFail = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tandai gagal") }
            }

            if (currentTask.status == TaskStatus.SENT) {
                Text("Terkirim", style = MaterialTheme.typography.titleMedium)
            }

            if (showReassign) {
                ReassignDialog(
                    accounts = accounts.filter { it.id != currentTask.targetAccountId },
                    onDismiss = { showReassign = false },
                    onConfirm = { id ->
                        viewModel.reassign(id)
                        showReassign = false
                    }
                )
            }

            if (showFail) {
                AlertDialog(
                    onDismissRequest = { showFail = false },
                    title = { Text("Tandai tugas gagal?") },
                    text = { Text("Tugas akan ditandai FAILED dan bisa dipindah ke akun lain nanti.") },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.markFailed("Ditandai gagal manual")
                            showFail = false
                        }) { Text("Ya") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFail = false }) { Text("Batal") }
                    }
                )
            }
        }
    }
}

internal fun taskDetailFactory(taskId: Long) = viewModelFactory {
    initializer {
        val app = this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
        TaskDetailViewModel(app!!, taskId)
    }
}

@Composable
private fun ReassignDialog(
    accounts: List<id.dian.musehub.data.Account>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pindah ke akun") },
        text = {
            Column {
                if (accounts.isEmpty()) {
                    Text("Tidak ada akun lain.")
                }
                accounts.forEach { account ->
                    TextButton(onClick = { onConfirm(account.id) }) { Text(account.label) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
