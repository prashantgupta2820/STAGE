package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CommissionOrder
import com.example.data.CommissionStatus
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.MessageType
import com.example.data.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.CommissionStatusChip
import com.example.ui.components.StageEmptyState
import com.example.ui.theme.StageChampagneGold

@Composable
fun MessagesAndCommissionsScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    commissionsState: UiState<List<CommissionOrder>>,
    activeConversationId: String?,
    activeMessagesState: UiState<List<DirectMessage>>,
    isSubmitting: Boolean,
    onSelectConversation: (String?) -> Unit,
    onSendMessage: (Conversation, String, () -> Unit) -> Unit,
    onUpdateCommissionStatus: (CommissionOrder, CommissionStatus) -> Unit,
    onExploreCreators: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Messages, 1 = Commissions

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConversation = remember(conversations, activeConversationId) {
        conversations.firstOrNull { it.id == activeConversationId }
    }

    if (activeConversation != null) {
        BackHandler { onSelectConversation(null) }
        ConversationDetailView(
            currentUserId = currentUserId,
            conversation = activeConversation,
            messagesState = activeMessagesState,
            onBack = { onSelectConversation(null) },
            onSend = { text, onSent -> onSendMessage(activeConversation, text, onSent) },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Studio Inbox",
                style = MaterialTheme.typography.headlineMedium
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Messages", "Commissions")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("inbox_tab_${label.lowercase()}")
                    ) {
                        Text(label)
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

        if (selectedTab == 0) {
            when (conversationsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> StageEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "Could not load messages",
                    subtitle = conversationsState.message
                )
                is UiState.Success -> {
                    if (conversations.isEmpty()) {
                        StageEmptyState(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "No direct messages yet",
                            subtitle = "Visit any campus creator's profile to message them or request a commission.",
                            actionLabel = "Explore Creators",
                            onAction = onExploreCreators
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(conversations, key = { it.id }) { conv ->
                                val peerId = conv.participantIds.firstOrNull { it != currentUserId } ?: currentUserId
                                val peerName = conv.participantNames[peerId] ?: "Campus Creator"
                                val peerHandle = conv.participantHandles[peerId] ?: "artist"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectConversation(conv.id) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("conversation_${conv.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ArtistAvatar(
                                        avatarKey = "",
                                        displayName = peerName,
                                        size = 48.dp,
                                        highlightRing = conv.hasActiveCommission
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = peerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (conv.hasActiveCommission) {
                                                Surface(
                                                    color = StageChampagneGold.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(50)
                                                ) {
                                                    Text(
                                                        text = "Commission",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = StageChampagneGold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "@$peerHandle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        } else {
            when (commissionsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> StageEmptyState(
                    icon = Icons.Filled.Handshake,
                    title = "Could not load commissions",
                    subtitle = commissionsState.message
                )
                is UiState.Success -> {
                    val orders = commissionsState.data
                    if (orders.isEmpty()) {
                        StageEmptyState(
                            icon = Icons.Filled.Handshake,
                            title = "No commission orders yet",
                            subtitle = "Order custom artwork or music from an artist's profile, or accept incoming campus briefs here.",
                            actionLabel = "Browse Artists",
                            onAction = onExploreCreators
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(orders, key = { it.id }) { order ->
                                CommissionOrderCard(
                                    order = order,
                                    currentUserId = currentUserId,
                                    isSubmitting = isSubmitting,
                                    onUpdateStatus = { newStatus -> onUpdateCommissionStatus(order, newStatus) },
                                    onOpenChat = { onSelectConversation(order.conversationId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationDetailView(
    currentUserId: String,
    conversation: Conversation,
    messagesState: UiState<List<DirectMessage>>,
    onBack: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val peerId = conversation.participantIds.firstOrNull { it != currentUserId } ?: currentUserId
    val peerName = conversation.participantNames[peerId] ?: "Campus Creator"
    val peerHandle = conversation.participantHandles[peerId] ?: "artist"
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to inbox")
            }
            ArtistAvatar(avatarKey = "", displayName = peerName, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(peerName, style = MaterialTheme.typography.titleMedium)
                Text(
                    "@$peerHandle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

        when (messagesState) {
            is UiState.Loading -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            is UiState.Error -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(messagesState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == currentUserId
                        val isCommissionNotice = msg.messageType != MessageType.TEXT.raw
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isMine) 18.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 18.dp
                                ),
                                color = when {
                                    isCommissionNotice -> MaterialTheme.colorScheme.primaryContainer
                                    isMine -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (isCommissionNotice) {
                                    BorderStroke(1.dp, StageChampagneGold.copy(alpha = 0.55f))
                                } else null,
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        isCommissionNotice -> MaterialTheme.colorScheme.onPrimaryContainer
                                        isMine -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it.take(600) },
                placeholder = { Text("Message $peerName...") },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            IconButton(
                onClick = {
                    onSend(inputText) { inputText = "" }
                },
                enabled = inputText.isNotBlank(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("send_chat_message_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CommissionOrderCard(
    order: CommissionOrder,
    currentUserId: String,
    isSubmitting: Boolean,
    onUpdateStatus: (CommissionStatus) -> Unit,
    onOpenChat: () -> Unit
) {
    val isArtist = order.artistId == currentUserId
    val status = order.resolvedStatus

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                CommissionStatusChip(status = status)
            }

            Text(
                text = if (isArtist) {
                    "Client: ${order.clientName} • $${order.budgetUsd} • ${order.deadlineLabel}"
                } else {
                    "Artist: ${order.artistName} • $${order.budgetUsd} • ${order.deadlineLabel}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = order.brief,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Open Thread")
                }

                if (isArtist) {
                    when (status) {
                        CommissionStatus.REQUESTED -> {
                            Button(
                                onClick = { onUpdateStatus(CommissionStatus.ACCEPTED) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Accept")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(CommissionStatus.DECLINED) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Decline")
                            }
                        }
                        CommissionStatus.ACCEPTED -> {
                            Button(
                                onClick = { onUpdateStatus(CommissionStatus.IN_PROGRESS) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Start Work")
                            }
                        }
                        CommissionStatus.IN_PROGRESS -> {
                            Button(
                                onClick = { onUpdateStatus(CommissionStatus.COMPLETED) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Mark Completed")
                            }
                        }
                        CommissionStatus.COMPLETED, CommissionStatus.DECLINED -> Unit
                    }
                } else {
                    when (status) {
                        CommissionStatus.REQUESTED -> {
                            OutlinedButton(
                                onClick = { onUpdateStatus(CommissionStatus.DECLINED) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Cancel")
                            }
                        }
                        CommissionStatus.IN_PROGRESS -> {
                            Button(
                                onClick = { onUpdateStatus(CommissionStatus.COMPLETED) },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Confirm Done")
                            }
                        }
                        CommissionStatus.ACCEPTED, CommissionStatus.COMPLETED, CommissionStatus.DECLINED -> Unit
                    }
                }
            }
        }
    }
}
