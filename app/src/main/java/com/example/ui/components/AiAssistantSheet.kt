package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiActionDraft
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.FinanceScope
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DairyFormat
import com.example.util.VoiceMicButton
import com.example.viewmodel.AiPanelState

@Composable
fun AiAssistantSheet(
    aiState: AiPanelState,
    language: AppLanguage,
    onAskAi: (String) -> Unit,
    onExecuteAction: (AiActionDraft) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var utterance by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.aiAssistantTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = utterance,
                    onValueChange = { utterance = it },
                    placeholder = { Text(strings.voiceAiHint) },
                    trailingIcon = {
                        VoiceMicButton(
                            language = language,
                            contentDescription = strings.voiceAiEntry,
                            testTag = "ai_assistant_mic",
                            onResult = { spoken ->
                                utterance = spoken
                                onAskAi(spoken)
                            }
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("ai_assistant_input")
                )

                Button(
                    enabled = !aiState.isLoading && utterance.isNotBlank(),
                    onClick = { onAskAi(utterance) },
                    modifier = Modifier.fillMaxWidth().testTag("ai_assistant_send")
                ) {
                    if (aiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.voiceAiEntry)
                    }
                }

                if (aiState.error != null) {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer) {
                        Text(aiState.error, style = MaterialTheme.typography.bodySmall, color = ExpenseRose, modifier = Modifier.padding(10.dp))
                    }
                }

                if (aiState.lastReply.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.lastReply,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                aiState.pendingActions.forEach { action ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(action.actionType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            val desc = buildString {
                                if (action.customerName.isNotBlank()) append(action.customerName).append(" ")
                                if (action.title.isNotBlank()) append(action.title).append(" ")
                                if (action.quantityLitres > 0) append("${action.quantityLitres}L ")
                                if (action.amount > 0) append(DairyFormat.formatMoney(action.amount, strings.currencySymbol))
                            }
                            Text(desc.ifBlank { action.notes }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Button(
                                onClick = { onExecuteAction(action) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.aiApplyAction)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (aiState.lastReply.isNotBlank() || aiState.pendingActions.isNotEmpty()) {
                TextButton(onClick = onClear) { Text(strings.aiClear) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun VoiceLedgerSheet(
    scope: FinanceScope,
    aiState: AiPanelState,
    language: AppLanguage,
    onParseLedger: (String, FinanceScope) -> Unit,
    onRemoveDraft: (Int) -> Unit,
    onCommitDrafts: (FinanceScope) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var inputText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.voiceLedgerTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.voiceLedgerHint) },
                    trailingIcon = {
                        VoiceMicButton(
                            language = language,
                            contentDescription = strings.voiceAiEntry,
                            testTag = "voice_ledger_mic",
                            onResult = { spoken ->
                                inputText = spoken
                                onParseLedger(spoken, scope)
                            }
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("voice_ledger_input")
                )

                Button(
                    enabled = !aiState.isLoading && inputText.isNotBlank(),
                    onClick = { onParseLedger(inputText, scope) },
                    modifier = Modifier.fillMaxWidth().testTag("voice_ledger_parse_button")
                ) {
                    if (aiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(strings.voiceAiEntry)
                    }
                }

                if (aiState.error != null) {
                    Text(aiState.error, style = MaterialTheme.typography.bodySmall, color = ExpenseRose)
                }

                aiState.ledgerDrafts.forEachIndexed { idx, draft ->
                    val isInc = draft.type == "INCOME"
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${draft.type} • ${draft.category}", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                (if (isInc) "+" else "-") + DairyFormat.formatMoney(draft.amount, strings.currencySymbol),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (isInc) IncomeEmerald else ExpenseRose
                            )
                            IconButton(onClick = { onRemoveDraft(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (aiState.ledgerDrafts.isNotEmpty()) {
                Button(
                    onClick = { onCommitDrafts(scope); onDismiss() },
                    modifier = Modifier.testTag("voice_ledger_commit_button")
                ) {
                    Text(strings.saveAllEntries)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}
