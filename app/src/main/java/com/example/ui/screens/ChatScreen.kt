package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.ChatUtils
import com.example.data.model.CreatorStoryTray
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.example.util.ImageHelper
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    currentUserId: String,
    myProfile: UserProfile,
    storyTrays: List<CreatorStoryTray>,
    chatThreads: List<ChatThread>,
    publicProfiles: List<PublicProfile>,
    activePeer: PublicProfile?,
    activeMessagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onOpenStoryComposer: () -> Unit,
    onOpenStoryTray: (CreatorStoryTray) -> Unit,
    onOpenThread: (ChatThread) -> Unit,
    onOpenCreatorChat: (PublicProfile) -> Unit,
    onCloseConversation: () -> Unit,
    onSendMessage: (text: String, imageBase64: String?) -> Unit,
    onDeleteMessage: (chatId: String, messageId: String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit
) {
    if (activePeer != null) {
        BackHandler(onBack = onCloseConversation)
        val peerStoryTray = remember(storyTrays, activePeer.userId) {
            storyTrays.firstOrNull { it.authorId == activePeer.userId }
        }
        ConversationView(
            currentUserId = currentUserId,
            peer = activePeer,
            peerStoryTray = peerStoryTray,
            messagesState = activeMessagesState,
            onBack = onCloseConversation,
            onSendMessage = onSendMessage,
            onDeleteMessage = onDeleteMessage,
            onOpenPeerStory = { peerStoryTray?.let(onOpenStoryTray) },
            onOpenPeerProfile = { onOpenCreatorProfile(activePeer.userId) }
        )
    } else {
        BackHandler(onBack = onBack)
        ChatInboxView(
            currentUserId = currentUserId,
            myProfile = myProfile,
            storyTrays = storyTrays,
            chatThreads = chatThreads,
            publicProfiles = publicProfiles,
            onBack = onBack,
            onOpenStoryComposer = onOpenStoryComposer,
            onOpenStoryTray = onOpenStoryTray,
            onOpenThread = onOpenThread,
            onOpenCreatorChat = onOpenCreatorChat
        )
    }
}

@Composable
private fun ChatInboxView(
    currentUserId: String,
    myProfile: UserProfile,
    storyTrays: List<CreatorStoryTray>,
    chatThreads: List<ChatThread>,
    publicProfiles: List<PublicProfile>,
    onBack: () -> Unit,
    onOpenStoryComposer: () -> Unit,
    onOpenStoryTray: (CreatorStoryTray) -> Unit,
    onOpenThread: (ChatThread) -> Unit,
    onOpenCreatorChat: (PublicProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val normalizedQuery = searchQuery.trim().lowercase()

    val myStoryTray = remember(storyTrays, currentUserId) {
        storyTrays.firstOrNull { it.authorId == currentUserId }
    }
    val otherStoryTrays = remember(storyTrays, currentUserId) {
        storyTrays.filter { it.authorId != currentUserId }
    }
    val trayByAuthorId = remember(storyTrays) {
        storyTrays.associateBy { it.authorId }
    }
    val profileById = remember(publicProfiles) {
        publicProfiles.associateBy { it.userId }
    }

    val filteredThreads = remember(chatThreads, profileById, normalizedQuery, currentUserId) {
        chatThreads.filter { thread ->
            val peer = ChatUtils.resolvePeer(thread, currentUserId)
            val resolved = profileById[peer.userId] ?: peer
            normalizedQuery.isEmpty() ||
                resolved.handle.lowercase().contains(normalizedQuery) ||
                resolved.displayName.lowercase().contains(normalizedQuery) ||
                thread.lastMessageText.lowercase().contains(normalizedQuery)
        }
    }

    val existingPeerIds = remember(chatThreads, currentUserId) {
        chatThreads.map { ChatUtils.resolvePeer(it, currentUserId).userId }.toSet()
    }
    val suggestedCreators = remember(publicProfiles, existingPeerIds, currentUserId, normalizedQuery) {
        publicProfiles.filter { pub ->
            pub.userId != currentUserId &&
                pub.userId !in existingPeerIds &&
                (normalizedQuery.isEmpty() ||
                    pub.handle.lowercase().contains(normalizedQuery) ||
                    pub.displayName.lowercase().contains(normalizedQuery))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Messages",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            TextButton(
                onClick = onOpenStoryComposer,
                modifier = Modifier.testTag("header_add_story_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = PulseCoral,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Story", color = PulseCoral, fontWeight = FontWeight.Bold)
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search messages & creators...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("chat_search_input")
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Stories Tray inside Chat Section
            item {
                Column(modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)) {
                    Text(
                        text = "Stories",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.testTag("chat_stories_tray")
                    ) {
                        item {
                            YourStoryTrayBubble(
                                myProfile = myProfile,
                                ownTray = myStoryTray,
                                onBubbleClick = {
                                    if (myStoryTray != null) onOpenStoryTray(myStoryTray)
                                    else onOpenStoryComposer()
                                },
                                onAddClick = onOpenStoryComposer
                            )
                        }
                        items(otherStoryTrays, key = { it.authorId }) { tray ->
                            CreatorStoryBubble(
                                tray = tray,
                                onClick = { onOpenStoryTray(tray) }
                            )
                        }
                    }
                }
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 6.dp))
            }

            if (filteredThreads.isNotEmpty()) {
                item {
                    Text(
                        text = "Chats",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(filteredThreads, key = { it.id }) { thread ->
                    val rawPeer = ChatUtils.resolvePeer(thread, currentUserId)
                    val peer = profileById[rawPeer.userId] ?: rawPeer
                    val peerTray = trayByAuthorId[peer.userId]
                    ChatThreadRow(
                        thread = thread,
                        peer = peer,
                        currentUserId = currentUserId,
                        peerStoryTray = peerTray,
                        onRowClick = { onOpenThread(thread) },
                        onAvatarClick = {
                            if (peerTray != null) onOpenStoryTray(peerTray)
                            else onOpenThread(thread)
                        }
                    )
                }
            }

            if (suggestedCreators.isNotEmpty()) {
                item {
                    Text(
                        text = if (filteredThreads.isEmpty()) "Start a Chat" else "More Creators",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                items(suggestedCreators, key = { it.userId }) { creator ->
                    val creatorTray = trayByAuthorId[creator.userId]
                    SuggestedCreatorChatRow(
                        creator = creator,
                        storyTray = creatorTray,
                        onMessageClick = { onOpenCreatorChat(creator) },
                        onAvatarClick = {
                            if (creatorTray != null) onOpenStoryTray(creatorTray)
                            else onOpenCreatorChat(creator)
                        }
                    )
                }
            }

            if (filteredThreads.isEmpty() && suggestedCreators.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No conversations yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Share a story above or tap Message on any creator profile to start chatting.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YourStoryTrayBubble(
    myProfile: UserProfile,
    ownTray: CreatorStoryTray?,
    onBubbleClick: () -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onBubbleClick)
            .testTag("your_story_bubble")
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            CreatorAvatar(
                avatarKey = myProfile.avatarKey,
                displayName = myProfile.displayName,
                size = 62.dp,
                showStoryRing = ownTray != null,
                avatarBase64 = myProfile.avatarBase64
            )
            Surface(
                shape = CircleShape,
                color = NeonCyan,
                border = BorderStroke(2.dp, ObsidianBg),
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAddClick)
                    .testTag("add_story_plus_badge")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Post story",
                        tint = ObsidianBg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (ownTray != null) "Your Story" else "Add Story",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CreatorStoryBubble(
    tray: CreatorStoryTray,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("story_tray_item_${tray.authorId}")
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .border(
                    width = if (tray.hasUnviewed) 2.5.dp else 1.5.dp,
                    brush = if (tray.hasUnviewed) {
                        Brush.linearGradient(listOf(PulseCoral, NeonCyan))
                    } else {
                        Brush.linearGradient(listOf(BorderSubtle, BorderSubtle))
                    },
                    shape = CircleShape
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            CreatorAvatar(
                avatarKey = tray.authorAvatarKey,
                displayName = tray.authorDisplayName,
                size = 54.dp,
                showStoryRing = false,
                avatarBase64 = tray.authorAvatarBase64
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "@${tray.authorHandle}",
            style = MaterialTheme.typography.labelSmall,
            color = if (tray.hasUnviewed) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (tray.hasUnviewed) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChatThreadRow(
    thread: ChatThread,
    peer: PublicProfile,
    currentUserId: String,
    peerStoryTray: CreatorStoryTray?,
    onRowClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("chat_thread_row_${thread.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAvatarClick)
        ) {
            CreatorAvatar(
                avatarKey = peer.avatarKey,
                displayName = peer.displayName,
                size = 52.dp,
                showStoryRing = peerStoryTray != null,
                avatarBase64 = peer.avatarBase64
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = peer.displayName.ifBlank { "@${peer.handle}" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatRelativeTime(thread.lastMessageAt?.toDate()?.time),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            val prefix = if (thread.lastMessageSenderId == currentUserId) "You: " else ""
            val storyTag = if (!thread.lastMessageStoryId.isNullOrBlank()) "Story reply • " else ""
            Text(
                text = "$prefix$storyTag${thread.lastMessageText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SuggestedCreatorChatRow(
    creator: PublicProfile,
    storyTray: CreatorStoryTray?,
    onMessageClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onMessageClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .testTag("suggested_chat_creator_${creator.userId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAvatarClick)
        ) {
            CreatorAvatar(
                avatarKey = creator.avatarKey,
                displayName = creator.displayName,
                size = 46.dp,
                showStoryRing = storyTray != null,
                avatarBase64 = creator.avatarBase64
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = creator.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${creator.handle}",
                style = MaterialTheme.typography.bodySmall,
                color = NeonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = PulseCoral.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.4f))
        ) {
            Text(
                text = "Message",
                style = MaterialTheme.typography.labelMedium,
                color = PulseCoral,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ConversationView(
    currentUserId: String,
    peer: PublicProfile,
    peerStoryTray: CreatorStoryTray?,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSendMessage: (text: String, imageBase64: String?) -> Unit,
    onDeleteMessage: (chatId: String, messageId: String) -> Unit,
    onOpenPeerStory: () -> Unit,
    onOpenPeerProfile: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var attachedImageBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var pendingDeleteMsg by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val encoded = ImageHelper.encodeUriToCompactBase64(context, uri)
                isProcessingPhoto = false
                if (encoded != null) {
                    attachedImageBase64 = encoded
                }
            }
        }
    }

    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messageList.size) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Conversation Header
        Surface(color = MidnightSurface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("conversation_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to messages"
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (peerStoryTray != null) onOpenPeerStory() else onOpenPeerProfile()
                        }
                ) {
                    CreatorAvatar(
                        avatarKey = peer.avatarKey,
                        displayName = peer.displayName,
                        size = 42.dp,
                        showStoryRing = peerStoryTray != null,
                        avatarBase64 = peer.avatarBase64
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenPeerProfile)
                ) {
                    Text(
                        text = peer.displayName.ifBlank { "@${peer.handle}" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${peer.handle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
                IconButton(
                    onClick = onOpenPeerProfile,
                    modifier = Modifier.testTag("conversation_open_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "View profile",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = BorderSubtle)

        // Message List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PulseCoral)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    if (messagesState.data.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Say hi to @${peer.handle}!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messagesState.data, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                ChatMessageBubble(
                                    message = msg,
                                    isMine = isMine,
                                    onDeleteClick = if (isMine) { { pendingDeleteMsg = msg } } else null
                                )
                            }
                        }
                    }
                }
            }
        }

        // Attached photo pill preview
        val attachedBitmap = remember(attachedImageBase64) {
            ImageHelper.decodeBase64ToImageBitmap(attachedImageBase64)
        }
        if (attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightSurface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = attachedBitmap,
                    contentDescription = "Attached photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Photo ready to send",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedImageBase64 = null }) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove attached photo")
                }
            }
        }

        // Bottom Composer
        HorizontalDivider(color = BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isProcessingPhoto,
                modifier = Modifier.testTag("chat_attach_photo_button")
            ) {
                if (isProcessingPhoto) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NeonCyan)
                } else {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Attach photo",
                        tint = NeonCyan
                    )
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text("Message @${peer.handle}...") },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Spacer(modifier = Modifier.width(6.dp))
            val canSend = draft.trim().isNotEmpty() || !attachedImageBase64.isNullOrBlank()
            IconButton(
                onClick = {
                    if (canSend) {
                        onSendMessage(draft.trim(), attachedImageBase64)
                        draft = ""
                        attachedImageBase64 = null
                    }
                },
                enabled = canSend,
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (canSend) PulseCoral else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    pendingDeleteMsg?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMsg = null },
            title = { Text("Unsend message?") },
            text = { Text("This removes your message from the conversation.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMessage(target.chatId, target.id)
                        pendingDeleteMsg = null
                    }
                ) {
                    Text("Unsend", color = PulseCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMsg = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    onDeleteClick: (() -> Unit)?
) {
    val decodedPhoto = remember(message.imageBase64) {
        ImageHelper.decodeBase64ToImageBitmap(message.imageBase64)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (isMine && onDeleteClick != null) {
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete message",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) PulseCoral else SurfaceElevated,
            border = if (isMine) null else BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .widthIn(max = 280.dp)
                .testTag("chat_message_bubble_${message.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                if (!message.storyId.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.25f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Story: ${message.storyPreviewCaption ?: "Reply"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (decodedPhoto != null) {
                    Image(
                        bitmap = decodedPhoto,
                        contentDescription = "Shared photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (message.text.isNotBlank() && !(decodedPhoto != null && message.text == "Photo")) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatRelativeTime(message.createdAt?.toDate()?.time),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}
