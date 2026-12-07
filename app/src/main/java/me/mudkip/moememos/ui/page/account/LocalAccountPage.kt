package me.mudkip.moememos.ui.page.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.model.LocalAccount
import me.mudkip.moememos.data.model.displayName
import me.mudkip.moememos.data.model.displayTitle
import me.mudkip.moememos.ext.string

@Composable
fun LocalAccountPage(
    innerPadding: PaddingValues,
    localAccount: LocalAccount,
    showSwitchAccountButton: Boolean,
    transferTargets: List<Account>,
    transferInProgress: Boolean,
    backupInProgress: Boolean,
    onUpdateLocalName: (String) -> Unit,
    onSwitchAccount: () -> Unit,
    onTransferLocalMemos: (Account) -> Unit,
    onExportLocalAccount: () -> Unit,
    onImportLocalAccount: () -> Unit,
) {
    var showTransferDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    val resolvedName = localAccount.displayName(R.string.local_account.string)

    LazyColumn(contentPadding = innerPadding) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp)
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(CircleShape),
                        )
                        Text(
                            resolvedName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { showEditNameDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = R.string.edit_local_username.string,
                            )
                        }
                    }
                    if (localAccount.name.isNotBlank()) {
                        Text(
                            R.string.local_account.string,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Text(
                        R.string.local_account_description.string,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        R.string.local_account_non_removable.string,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        if (showSwitchAccountButton) {
            item {
                FilledTonalButton(
                    onClick = onSwitchAccount,
                    enabled = !backupInProgress && !transferInProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(R.string.switch_account.string)
                }
            }
        }

        if (transferTargets.isNotEmpty()) {
            item {
                FilledTonalButton(
                    onClick = { showTransferDialog = true },
                    enabled = !transferInProgress && !backupInProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(R.string.transfer_local_memos.string)
                }
            }
        }

        item {
            FilledTonalButton(
                onClick = onExportLocalAccount,
                enabled = !backupInProgress && !transferInProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                contentPadding = PaddingValues(10.dp)
            ) {
                Text(R.string.export_local_account.string)
            }
        }

        item {
            FilledTonalButton(
                onClick = onImportLocalAccount,
                enabled = !backupInProgress && !transferInProgress,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                contentPadding = PaddingValues(10.dp),
            ) { Text(R.string.import_local_account.string) }
            Text(
                R.string.local_backup_description.string,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }

        if (backupInProgress) {
            item {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(R.string.local_backup_processing.string, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }

    if (showEditNameDialog) {
        EditLocalUsernameDialog(
            initialName = localAccount.name,
            onConfirm = { newName ->
                showEditNameDialog = false
                onUpdateLocalName(newName)
            },
            onDismiss = { showEditNameDialog = false },
        )
    }

    if (showTransferDialog) {
        TransferLocalMemosDialog(
            targets = transferTargets,
            onConfirm = { target ->
                showTransferDialog = false
                onTransferLocalMemos(target)
            },
            onDismiss = { showTransferDialog = false }
        )
    }
}

@Composable
fun EditLocalUsernameDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(R.string.edit_local_username.string) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 40) text = it.replace("\n", "") },
                    singleLine = true,
                    placeholder = { Text(R.string.local_username_placeholder.string) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = R.string.local_username_hint.string,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) {
                Text(R.string.confirm.string)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(R.string.cancel.string)
            }
        },
    )
}

@Composable
private fun TransferLocalMemosDialog(
    targets: List<Account>,
    onConfirm: (Account) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(targets.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(R.string.transfer_local_memos.string) },
        text = {
            Column {
                Text(R.string.transfer_local_memos_message.string)
                targets.forEach { account ->
                    val info = account.getAccountInfo()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .selectable(
                                selected = selected.accountKey() == account.accountKey(),
                                onClick = { selected = account },
                                role = Role.RadioButton
                            )
                    ) {
                        RadioButton(
                            selected = selected.accountKey() == account.accountKey(),
                            onClick = null
                        )
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(info?.displayTitle().orEmpty())
                            Text(
                                info?.host.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }) {
                Text(R.string.transfer_local_memos.string)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(R.string.cancel.string)
            }
        }
    )
}
