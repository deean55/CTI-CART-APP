package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.example.cti_cart.data.ChatRepository
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.ChatSummary
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.EmptyState
import com.example.cti_cart.ui.designsystem.SkeletonList
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.designsystem.revealOnce
import com.example.cti_cart.ui.designsystem.rememberRevealSet
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// -------------------- HELPERS --------------------

/** "now", "5m", "3h", "Yesterday", "Mon", "12 Dec" — compact label for list rows. */
fun relativeTime(millis: Long, now: Long = System.currentTimeMillis()): String {
    if (millis <= 0L) return ""
    val diff = now - millis
    if (diff < 60_000L) return "now"
    if (diff < 3_600_000L) return "${diff / 60_000L}m"
    fun day(t: Long) = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val days = Math.round((day(now) - day(millis)) / 86_400_000.0)
    return when {
        days <= 0L -> "${diff / 3_600_000L}h"
        days == 1L -> "Yesterday"
        days < 7L -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))
    }
}

// -------------------- STATE --------------------

class MessagesState {
    var chats by mutableStateOf<List<ChatSummary>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    internal var reloadKey by mutableIntStateOf(0)
    fun reload() { reloadKey++ }
}

@Composable
fun rememberMyChats(): MessagesState {
    val state = remember { MessagesState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.reloadKey) {
        if (state.chats.isEmpty()) state.isLoading = true
        ChatRepository.listMyChats(
            onResult = { state.chats = it; state.error = null; state.isLoading = false },
            onFailure = { state.error = it.message ?: "Couldn't load your messages."; state.isLoading = false }
        )
    }
    return state
}

// -------------------- SCREEN --------------------

@Composable
fun MessagesScreen(navController: NavController, supplier: Boolean) {
    RoleTheme(supplier = supplier) {
        val state = rememberMyChats()
        val me = FirebaseRepository.auth.currentUser?.uid ?: ""
        MessagesLayout(
            chats = state.chats,
            myUid = me,
            isLoading = state.isLoading,
            error = state.error,
            onRetry = { state.reload() },
            onBack = { navController.popBackStack() },
            onOpen = { navController.navigate("chat/${it.id}") }
        )
    }
}

/** Stateless layout (also used for previews). */
@Composable
fun MessagesLayout(
    chats: List<ChatSummary>,
    myUid: String,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpen: (ChatSummary) -> Unit,
    now: Long = System.currentTimeMillis()
) {
    val c = CtiTheme.colors
    val unreadCount = chats.count { it.unread(myUid) }
    Column(Modifier.fillMaxSize().glassScreen()) {
        CtiTopBar(
            title = "Messages",
            subtitle = if (unreadCount > 0) "$unreadCount unread" else null,
            onBack = onBack
        )
        when {
            isLoading && chats.isEmpty() -> SkeletonList(count = 4, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            error != null && chats.isEmpty() -> EmptyState(
                title = "Couldn't load messages",
                message = error,
                actionText = "Try again",
                onAction = onRetry
            )
            chats.isEmpty() -> EmptyState(
                title = "No conversations yet",
                message = "When a shop shows interest in a job — or you do — your chat will appear here."
            )
            else -> {
                val seen = rememberRevealSet()
                LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                itemsIndexed(chats, key = { _, it -> it.id }) { index, chat ->
                    ChatRow(chat, myUid, now, Modifier.revealOnce(seen, chat.id, index)) { onOpen(chat) }
                }
            }
            }
        }
    }
}

@Composable
private fun ChatRow(chat: ChatSummary, myUid: String, now: Long, modifier: Modifier, onClick: () -> Unit) {
    val c = CtiTheme.colors
    val unread = chat.unread(myUid)
    val name = chat.otherName(myUid)
    val preview = when {
        chat.lastMessage.isBlank() -> "No messages yet — say hello"
        chat.lastSenderId == myUid -> "You: ${chat.lastMessage}"
        else -> chat.lastMessage
    }
    CtiCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, size = 48)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        relativeTime(chat.sortTime, now),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unread) c.accentOnSurface else c.inkMute
                    )
                }
                if (chat.partName.isNotBlank()) {
                    Text(
                        chat.partName,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.accentOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (unread) c.ink else c.inkDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (unread) {
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent))
                    }
                }
            }
        }
    }
}

@Composable
fun Avatar(name: String, size: Int = 44) {
    val c = CtiTheme.colors
    val initial = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(c.surfaceTint),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = c.accentOnSurface
        )
    }
}
