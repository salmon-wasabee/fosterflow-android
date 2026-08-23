package org.dogathon.fosterflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dogathon.fosterflow.domain.Conversation
import org.dogathon.fosterflow.domain.Message
import org.dogathon.fosterflow.ui.theme.Cream
import org.dogathon.fosterflow.ui.theme.Forest
import org.dogathon.fosterflow.ui.theme.Leaf
import java.text.DateFormat
import java.util.Date

/**
 * A local inbox and conversation UI. The caller owns persistence and authorization.
 *
 * [messages] may contain messages for every thread; this screen filters them by conversation.
 * Sending and read-state callbacks use stable IDs so the ViewModel does not need to expose its
 * repository to Compose.
 */
@Composable
fun MessagesScreen(
    currentAccountId: String,
    conversations: List<Conversation>,
    messages: List<Message>,
    busy: Boolean,
    requestedConversationId: String?,
    onRequestedConversationConsumed: () -> Unit,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    onSendMessage: (conversationId: String, body: String) -> Unit,
    onMarkConversationRead: (conversationId: String) -> Unit,
) {
    var selectedConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedConversation = conversations.firstOrNull { it.id == selectedConversationId }

    LaunchedEffect(requestedConversationId, conversations) {
        val requested = requestedConversationId ?: return@LaunchedEffect
        if (conversations.any { it.id == requested }) {
            selectedConversationId = requested
            onMarkConversationRead(requested)
        }
        onRequestedConversationConsumed()
    }

    if (selectedConversation == null) {
        ConversationList(
            currentAccountId = currentAccountId,
            conversations = conversations,
            messages = messages,
            notificationsEnabled = notificationsEnabled,
            onEnableNotifications = onEnableNotifications,
            onSelect = { conversationId ->
                selectedConversationId = conversationId
                onMarkConversationRead(conversationId)
            },
        )
    } else {
        BackHandler { selectedConversationId = null }
        ConversationDetail(
            currentAccountId = currentAccountId,
            conversation = selectedConversation,
            messages = messages.filter { it.conversationId == selectedConversation.id },
            busy = busy,
            onBack = { selectedConversationId = null },
            onSend = { body -> onSendMessage(selectedConversation.id, body) },
        )
    }
}

@Composable
private fun ConversationList(
    currentAccountId: String,
    conversations: List<Conversation>,
    messages: List<Message>,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val ordered = conversations.sortedByDescending { it.updatedAt }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeading(
                title = "Messages",
                subtitle = "Private updates between foster homes and the shelter team",
            )
        }
        item {
            Surface(color = Forest, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Keep care coordinated", color = Color.White, fontWeight = FontWeight.Black)
                    Text(
                        "Use each pet's thread for handoffs, check-ins, and questions. For emergencies, call the shelter directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = .82f),
                    )
                }
            }
        }
        item {
            Surface(
                color = if (notificationsEnabled) Color(0xFFE3F4E8) else Color.White,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = if (notificationsEnabled) 0.dp else 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (notificationsEnabled) "🔔" else "🔕")
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (notificationsEnabled) "Message alerts are on" else "Get message alerts",
                            fontWeight = FontWeight.Bold,
                            color = Forest,
                        )
                        Text(
                            if (notificationsEnabled) {
                                "Alerts hide pet names, foster names, and message contents."
                            } else {
                                "Android will ask before this demo posts private alerts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    if (!notificationsEnabled) {
                        Button(onClick = onEnableNotifications) { Text("Enable") }
                    }
                }
            }
        }

        if (ordered.isEmpty()) {
            item {
                EmptyState(
                    symbol = "💬",
                    title = "No conversations yet",
                    body = "A private thread appears when the shelter starts a foster conversation.",
                )
            }
        } else {
            items(ordered, key = { it.id }) { conversation ->
                val threadMessages = messages.filter { it.conversationId == conversation.id }
                val latest = threadMessages.maxByOrNull { it.sentAt }
                val unread = threadMessages.count {
                    !it.isRead && it.senderAccountId != currentAccountId
                }
                ConversationRow(
                    conversation = conversation,
                    latestMessage = latest,
                    unreadCount = unread,
                    currentAccountId = currentAccountId,
                    onClick = { onSelect(conversation.id) },
                )
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    latestMessage: Message?,
    unreadCount: Int,
    currentAccountId: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = if (unreadCount > 0) Leaf else Color(0xFFE7EEE9), shape = RoundedCornerShape(16.dp)) {
                Text("💬", modifier = Modifier.padding(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conversation.subject,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (unreadCount > 0) FontWeight.Black else FontWeight.Bold,
                        color = Forest,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatMessageTime(latestMessage?.sentAt ?: conversation.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    when {
                        latestMessage == null -> "Conversation started"
                        latestMessage.senderAccountId == currentAccountId -> "You: ${latestMessage.body}"
                        else -> latestMessage.body
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unreadCount > 0) {
                Surface(color = Leaf, shape = RoundedCornerShape(50)) {
                    Text(
                        unreadCount.coerceAtMost(99).toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationDetail(
    currentAccountId: String,
    conversation: Conversation,
    messages: List<Message>,
    busy: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
) {
    var draft by rememberSaveable(conversation.id) { mutableStateOf("") }
    var pendingBody by rememberSaveable(conversation.id) { mutableStateOf<String?>(null) }
    var pendingSince by rememberSaveable(conversation.id) { mutableLongStateOf(0L) }
    var observedSendBusy by rememberSaveable(conversation.id) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val orderedMessages = messages.sortedBy { it.sentAt }

    LaunchedEffect(busy, messages, pendingBody) {
        val body = pendingBody ?: return@LaunchedEffect
        if (busy) {
            observedSendBusy = true
        } else if (observedSendBusy) {
            val persisted = messages.any {
                it.senderAccountId == currentAccountId &&
                    it.body == body &&
                    it.sentAt >= pendingSince
            }
            if (persisted && draft.trim() == body) draft = ""
            pendingBody = null
            observedSendBusy = false
        }
    }

    val send: () -> Unit = {
        val body = draft.trim()
        if (body.isNotEmpty() && !busy && pendingBody == null) {
            pendingBody = body
            pendingSince = System.currentTimeMillis()
            onSend(body)
            focusManager.clearFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .imePadding(),
    ) {
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) { Text("‹ Inbox") }
                    Column(Modifier.weight(1f)) {
                        Text(
                            conversation.subject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Forest,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Foster home ↔ shelter",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFF0E8DC))
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (orderedMessages.isEmpty()) {
                item {
                    EmptyState(
                        symbol = "👋",
                        title = "Start the conversation",
                        body = "Share a care update or ask the shelter team a question.",
                    )
                }
            }
            items(orderedMessages, key = { it.id }) { message ->
                MessageBubble(
                    message = message,
                    sentByCurrentUser = message.senderAccountId == currentAccountId,
                )
            }
        }

        Surface(color = Color.White, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(1000) },
                    label = { Text("Message") },
                    placeholder = { Text("Share an update…") },
                    supportingText = { Text("${draft.length}/1000") },
                    minLines = 1,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = draft.isNotBlank() && !busy && pendingBody == null,
                    onClick = send,
                    modifier = Modifier.padding(bottom = 24.dp),
                ) { Text(if (busy || pendingBody != null) "…" else "Send") }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message, sentByCurrentUser: Boolean) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .align(if (sentByCurrentUser) Alignment.CenterEnd else Alignment.CenterStart)
                .widthIn(max = 310.dp),
            color = if (sentByCurrentUser) Forest else Color.White,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (sentByCurrentUser) 18.dp else 5.dp,
                bottomEnd = if (sentByCurrentUser) 5.dp else 18.dp,
            ),
            shadowElevation = if (sentByCurrentUser) 0.dp else 1.dp,
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (sentByCurrentUser) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    formatMessageTime(message.sentAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sentByCurrentUser) Color.White.copy(alpha = .68f) else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

private fun formatMessageTime(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochMillis))
