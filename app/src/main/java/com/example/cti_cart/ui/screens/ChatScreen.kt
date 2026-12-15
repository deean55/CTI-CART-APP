package com.example.cti_cart.ui.screens

import androidx.compose.ui.graphics.graphicsLayer
import com.example.cti_cart.ui.designsystem.ctiFieldBackground
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.cti_cart.data.ChatRepository
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.ChatMessage
import com.example.cti_cart.model.ChatSummary
import com.example.cti_cart.ui.designsystem.CtiTopBar
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.ctiFieldColors
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(chatId: String, onBack: (() -> Unit)? = null) {
    val me = FirebaseRepository.auth.currentUser?.uid ?: ""
    var chat by remember { mutableStateOf<ChatSummary?>(null) }
    var chatLoaded by remember { mutableStateOf(false) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var historyLoaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var myName by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }

    DisposableEffect(chatId) {
        val chatReg = ChatRepository.listenChat(chatId) { chat = it; chatLoaded = true }
        val msgReg = ChatRepository.listenMessages(
            chatId,
            onChange = { messages = it; error = null; historyLoaded = true },
            onError = { error = it.message ?: "Couldn't load this conversation." }
        )
        ChatRepository.loadMyName { myName = it }
        ChatRepository.markRead(chatId) // opening the chat marks it read
        onDispose {
            chatReg.remove(); msgReg.remove()
            ChatRepository.markRead(chatId) // anything that arrived while open counts as read
        }
    }

    val supplierSide = chat?.let { it.supplierId == me } ?: false
    RoleTheme(supplier = supplierSide) {
        ChatLayout(
            title = chat?.otherName(me) ?: if (chatLoaded) "Chat" else "",
            subtitle = chat?.partName?.takeIf { it.isNotBlank() },
            messages = messages,
            historyLoaded = historyLoaded,
            myUid = me,
            input = input,
            onInputChange = { input = it },
            error = error,
            onBack = onBack,
            onSend = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                    ChatRepository.sendMessage(chat, chatId, text, myName) { error = it.message ?: "Message not sent." }
                    input = ""
                }
            }
        )
    }
}

/** Stateless layout (also used for previews). */
@Composable
fun ChatLayout(
    title: String,
    subtitle: String?,
    messages: List<ChatMessage>,
    myUid: String,
    input: String,
    onInputChange: (String) -> Unit,
    error: String?,
    onBack: (() -> Unit)?,
    onSend: () -> Unit,
    /** False until the first snapshot has arrived; messages in that snapshot never pop in. */
    historyLoaded: Boolean = true
) {
    val c = CtiTheme.colors
    val listState = rememberLazyListState()
    val popTracker = remember { PopTracker() }
    if (historyLoaded && popTracker.baseline == null) popTracker.baseline = messages.map { it.id }.toHashSet()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    // Keep the latest message in view when the keyboard opens/closes or the input grows to more lines.
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeBottom > 0) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }
    LaunchedEffect(input.count { it == '\n' }.coerceAtMost(4)) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    Column(
        Modifier
            .fillMaxSize()
            .glassScreen()
            .imePadding()
    ) {
        CtiTopBar(title = title, subtitle = subtitle, onBack = onBack)

        if (error != null) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty() && error == null) {
                Text(
                    "No messages yet.\nSay hello and share any details about the part.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMute,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                itemsIndexed(messages, key = { i, m -> m.id.ifBlank { "$i" } }) { index, m ->
                    val mine = m.senderId == myUid
                    val sameSenderAsPrev = messages.getOrNull(index - 1)?.senderId == m.senderId
                    val popIn = remember(m.id) { popTracker.shouldPop(m.id) }
                    Bubble(m, mine, topGap = if (index > 0 && !sameSenderAsPrev) 8 else 0, popIn = popIn)
                }
            }
        }

        InputBar(input, onInputChange, onSend)
    }
}

/** Remembers which messages were already there when the chat opened, so only later ones pop in (once). */
private class PopTracker {
    var baseline: Set<String>? = null
    private val played = HashSet<String>()
    fun shouldPop(id: String): Boolean {
        val b = baseline ?: return false
        return id !in b && played.add(id)
    }
}

@Composable
private fun Bubble(m: ChatMessage, mine: Boolean, topGap: Int, popIn: Boolean = false) {
    val c = CtiTheme.colors
    val reduced = com.example.cti_cart.ui.theme.LocalReducedMotion.current
    val pop = remember { androidx.compose.animation.core.Animatable(if (popIn && !reduced) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (popIn && !reduced) pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))
    }
    val shape = RoundedCornerShape(
        topStart = 18.dp, topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 18.dp
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = topGap.dp)
            .graphicsLayer {
                // new messages scale up from 0.9 and fade in, growing out of the sender's side
                val p = pop.value
                val s = 0.9f + 0.1f * p
                scaleX = s; scaleY = s
                alpha = p.coerceIn(0f, 1f)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (mine) 1f else 0f, 1f)
            },
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .then(
                    if (mine) Modifier.background(com.example.cti_cart.ui.designsystem.accentBrush())
                    else Modifier.background(c.surfaceTint).border(1.dp, c.hairline, shape)
                )
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Text(
                m.message,
                style = MaterialTheme.typography.bodyLarge,
                color = if (mine) c.onAccent else c.ink
            )
            if (m.timestamp > 0L) {
                Text(
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(m.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mine) c.onAccent.copy(alpha = 0.70f) else c.inkMute,
                    modifier = Modifier.align(Alignment.End).padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun InputBar(input: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    val c = CtiTheme.colors
    val canSend = input.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .background(com.example.cti_cart.ui.designsystem.GlassTokens.SheetFill)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = onChange,
            placeholder = { Text("Message") },
            shape = RoundedCornerShape(24.dp),
            colors = ctiFieldColors(),
            minLines = 1,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.weight(1f).ctiFieldBackground(RoundedCornerShape(24.dp))
        )
        Spacer(Modifier.size(10.dp))
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (canSend) c.accent else c.surfaceTint)
                .clickable(enabled = canSend, role = Role.Button, onClick = onSend),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                tint = if (canSend) c.onAccent else c.inkMute,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
