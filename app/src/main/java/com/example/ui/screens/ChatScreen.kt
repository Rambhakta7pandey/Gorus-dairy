package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.ChatMessage
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.util.VoiceMicButton
import com.example.viewmodel.DairyAppState

@Composable
fun ChatScreen(
    state: DairyAppState,
    messages: List<ChatMessage>,
    onSelectThread: (String) -> Unit,
    onSendMessage: (customerId: String, customerName: String, customerAuthUid: String, text: String) -> Unit
) {
    val strings = LocalStrings.current
    val role = state.profile.userRole
    val isCustomer = role == UserRole.CUSTOMER

    val selfCustomerId = state.myCustomerRecord?.id ?: state.profile.linkedCustomerId.ifBlank { state.profile.userId }
    val selfCustomerName = state.myCustomerRecord?.name ?: state.profile.ownerName
    val selfCustomerAuthUid = state.profile.userId

    var selectedThreadTarget by remember {
        mutableStateOf<Triple<String, String, String>?>(
            if (isCustomer) Triple(selfCustomerId, selfCustomerName, selfCustomerAuthUid) else null
        )
    }

    LaunchedEffect(selectedThreadTarget?.first) {
        onSelectThread(selectedThreadTarget?.first.orEmpty())
    }

    if (!isCustomer && selectedThreadTarget != null) {
        BackHandler {
            selectedThreadTarget = null
            onSelectThread("")
        }
    }

    val target = selectedThreadTarget
    if (target == null) {
        // Owner / Staff thread + customer directory list
        val mergedContacts = remember(state.chatThreads, state.customers) {
            val threadByCust = state.chatThreads.associateBy { it.customerId.ifBlank { it.id } }
            val result = mutableListOf<Triple<String, String, String>>()
            val seen = mutableSetOf<String>()
            state.chatThreads.forEach { th ->
                val cid = th.customerId.ifBlank { th.id }
                if (seen.add(cid)) {
                    result.add(Triple(cid, th.customerName.ifBlank { "Customer" }, th.customerAuthUid))
                }
            }
            state.customers.forEach { cust ->
                if (seen.add(cust.id)) {
                    result.add(Triple(cust.id, cust.name, cust.linkedAuthUid))
                }
            }
            result to threadByCust
        }
        val contacts = mergedContacts.first
        val threadMap = mergedContacts.second

        if (contacts.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(Icons.Rounded.ChatBubbleOutline, strings.chatEmptyMsg)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(contacts, key = { it.first }) { (cid, cname, cAuth) ->
                    val thread = threadMap[cid]
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedThreadTarget = Triple(cid, cname, cAuth) }
                            .testTag("chat_thread_$cid")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cname, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = thread?.lastMessage?.ifBlank { strings.chatEmptyMsg } ?: strings.chatEmptyMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        var messageText by remember { mutableStateOf("") }
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isCustomer) {
                        IconButton(onClick = {
                            selectedThreadTarget = null
                            onSelectThread("")
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Column {
                        Text(
                            text = if (isCustomer) state.workspaceProfile.businessName else target.second,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.chatWithFarmer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        EmptyStateCard(Icons.Rounded.ChatBubbleOutline, strings.chatEmptyMsg)
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderUid == state.profile.userId || msg.role == role
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(
                                    start = if (isMine) 48.dp else 0.dp,
                                    end = if (isMine) 0.dp else 48.dp
                                )
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                        else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text(strings.chatTypeHint) },
                    trailingIcon = {
                        VoiceMicButton(
                            language = state.language,
                            contentDescription = strings.chatTypeHint,
                            testTag = "chat_voice_mic",
                            onResult = { spoken ->
                                messageText = if (messageText.isBlank()) spoken else "$messageText $spoken"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    enabled = messageText.isNotBlank(),
                    onClick = {
                        val txt = messageText.trim()
                        if (txt.isNotEmpty()) {
                            onSendMessage(target.first, target.second, target.third, txt)
                            messageText = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
