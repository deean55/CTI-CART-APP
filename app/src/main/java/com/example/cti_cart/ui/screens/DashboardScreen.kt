package com.example.cti_cart.ui.screens

import com.example.cti_cart.data.ChatRepository
import com.example.cti_cart.ui.designsystem.UnreadBadge
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.data.model.Quote
import com.example.cti_cart.data.model.RFQ
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.GradientCard
import com.example.cti_cart.ui.designsystem.GlassDropdownMenu
import com.example.cti_cart.ui.designsystem.goldBorder
import com.example.cti_cart.ui.designsystem.IconBadge
import com.example.cti_cart.ui.designsystem.KpiTile
import com.example.cti_cart.ui.designsystem.RoleBadge
import com.example.cti_cart.ui.designsystem.SectionHeader
import com.example.cti_cart.ui.designsystem.SpecChip
import com.example.cti_cart.ui.designsystem.accentBrush
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme
import com.example.cti_cart.ui.theme.White
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar

// -------------------- COMMON --------------------

fun logout(navController: NavController) {
    FirebaseRepository.auth.signOut()
    clearStackAndNavigate(navController, "welcome")
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        .ifBlank { "U" }

/**
 * Dashboard header: avatar + greeting + user name, Switch role, and a menu with
 * the Logout menu.
 */
@Composable
fun DashboardHeader(
    title: String,
    navController: NavController,
    showSwitch: Boolean = true,
    showUserName: Boolean = false,
    supplier: Boolean = false
) {
    var userName by remember { mutableStateOf("Loading...") }
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val c = CtiTheme.colors

    // Fetch username
    LaunchedEffect(Unit) {
        val userId = FirebaseRepository.auth.currentUser?.uid

        if (userId != null) {
            FirebaseRepository.firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener {
                    userName = it.getString("fullName") ?: "User"
                }
                .addOnFailureListener {
                    userName = "User"
                }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accentBrush())
                    .goldBorder(CircleShape, 1.5.dp, hero = true),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (userName == "Loading...") "" else initials(userName),
                    color = c.onAccent,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.labelMedium, color = c.inkMute)
                Text(
                    if (showUserName) userName else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showSwitch) {
                CtiIconButton(
                    Icons.Filled.SwapHoriz, "Switch role",
                    onClick = { clearStackAndNavigate(navController, "role") }
                )
                Spacer(Modifier.width(8.dp))
            }
            Box {
                CtiIconButton(Icons.Filled.MoreVert, "Menu", onClick = { menuOpen = true })
                GlassDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Log out", style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null) },
                        onClick = {
                            menuOpen = false
                            logout(navController)
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        RoleBadge(supplier)
    }
}

/** Grid tile used on both dashboards. */
@Composable
fun DashboardTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    soon: Boolean = false,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    if (highlighted) {
        GradientCard(
            modifier = modifier.height(132.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            contentPadding = 16.dp,
            onClick = onClick
        ) {
            IconBadge(icon, c.onAccent, container = c.accent)
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        CtiCard(modifier = modifier.height(132.dp), onClick = onClick) {
            Row(verticalAlignment = Alignment.Top) {
                IconBadge(icon, if (soon) c.inkMute else c.accentOnSurface)
                Spacer(Modifier.weight(1f))
                if (soon) SpecChip("Soon")
                UnreadBadge(badgeCount)
            }
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMute, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** "Action needed" banner. */
@Composable
private fun ActionBanner(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    val c = CtiTheme.colors
    CtiCard(
        modifier = Modifier.fillMaxWidth(),
        color = c.accent.copy(alpha = 0.14f),
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(c.accent),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = c.onAccent, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.accentOnSurface)
        }
    }
}

// -------------------- SUPPLIER DASHBOARD --------------------

@Composable
fun SupplierDashboardScreen(navController: NavController) {
    RoleTheme(supplier = true) { SupplierDashboardContent(navController) }
}

@Composable
private fun SupplierDashboardContent(navController: NavController) {

    var showHistory by remember { mutableStateOf(false) }
    var openRfqs by remember { mutableStateOf<Int?>(null) }
    var myQuotes by remember { mutableStateOf<List<Quote>?>(null) }
    val c = CtiTheme.colors

    // Read-only counts for the KPI strip (same queries the RFQ / quote screens use).
    LaunchedEffect(Unit) {
        FirebaseRepository.getAllRFQs { openRfqs = it.size }
    }
    DisposableEffect(Unit) {
        val listener: ListenerRegistration? = FirebaseRepository.listenToMyQuotes(
            onResult = { myQuotes = it },
            onFailure = { myQuotes = emptyList() }
        )
        onDispose { listener?.remove() }
    }

    val unreadChats by rememberUnreadChats(asSupplier = true)

    val pending = myQuotes?.count { it.status.equals("Pending", true) }
    val accepted = myQuotes?.count { it.status.equals("Accepted", true) }
    val negotiating = myQuotes?.firstOrNull { it.status.equals("Negotiation", true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {

        DashboardHeader(
            title = "Supplier Dashboard",
            navController = navController,
            showUserName = true,
            supplier = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiTile(openRfqs, "Open RFQs", Icons.Filled.Search, c.accentOnSurface, Modifier.weight(1f).enterAnimation(0)) {
                navController.navigate("buyer_rfqs")
            }
            KpiTile(pending, "Quotes pending", Icons.Filled.Schedule, c.status.pending.content, Modifier.weight(1f).enterAnimation(1)) {
                navController.navigate("my_quotes")
            }
            KpiTile(accepted, "Quotes won", Icons.Filled.CheckCircle, c.status.accepted.content, Modifier.weight(1f).enterAnimation(2)) {
                navController.navigate("my_quotes")
            }
        }

        if (myQuotes != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(Modifier.padding(horizontal = 20.dp).enterAnimation(3)) {
                if (negotiating != null) {
                    ActionBanner(
                        "Buyer wants to negotiate",
                        negotiating.partName.ifBlank { "Open My quotes to respond" },
                        Icons.Filled.SwapHoriz
                    ) { navController.navigate("my_quotes") }
                } else if (myQuotes.isNullOrEmpty()) {
                    ActionBanner(
                        "Send your first quote",
                        "Browse RFQs from buyers near you",
                        Icons.Filled.Bolt
                    ) { navController.navigate("buyer_rfqs") }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionHeader("Your workshop", Modifier.padding(horizontal = 20.dp))
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile(
                    "Machines", "Add or view machines", Icons.Filled.PrecisionManufacturing,
                    Modifier.weight(1f).enterAnimation(4), highlighted = true
                ) { navController.navigate("view_machines") }
                DashboardTile(
                    "Company details", "Add or view details", Icons.Filled.Business,
                    Modifier.weight(1f).enterAnimation(5)
                ) { navController.navigate("add_details") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile(
                    "Buyer RFQs", openRfqs?.let { "$it open" } ?: "Find work nearby", Icons.AutoMirrored.Filled.List,
                    Modifier.weight(1f).enterAnimation(6)
                ) { navController.navigate("buyer_rfqs") }
                DashboardTile(
                    "My quotes", myQuotes?.let { "${it.size} sent" } ?: "Track your quotes", Icons.Filled.RequestQuote,
                    Modifier.weight(1f).enterAnimation(7)
                ) { navController.navigate("my_quotes") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile(
                    "My orders", "Track production", Icons.Filled.LocalShipping,
                    Modifier.weight(1f).enterAnimation(8)
                ) { navController.navigate("orders/supplier") }
                DashboardTile(
                    "Messages", "Chats with buyers", Icons.Filled.Chat,
                    Modifier.weight(1f).enterAnimation(8),
                    badgeCount = unreadChats
                ) { navController.navigate("messages/supplier") }
            }

            CtiCard(
                Modifier.fillMaxWidth().enterAnimation(9),
                onClick = { navController.navigate("view_certificates") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.WorkspacePremium, c.accentOnSurface, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Certificates", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("Add or view certifications", style = MaterialTheme.typography.bodySmall, color = c.inkMute)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = c.inkMute)
                }
            }

            CtiCard(
                Modifier.fillMaxWidth().animateContentSize().enterAnimation(10),
                onClick = { showHistory = !showHistory }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.History, c.accentOnSurface, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Activity history", style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
                    Icon(
                        if (showHistory) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (showHistory) "Collapse" else "Expand",
                        tint = c.inkMute
                    )
                }
                if (showHistory) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Recent supplier activity will be shown here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkDim
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// -------------------- BUYER DASHBOARD --------------------

@Composable
fun BuyerDashboardScreen(navController: NavController) {
    RoleTheme(supplier = false) { BuyerDashboardContent(navController) }
}

@Composable
private fun BuyerDashboardContent(navController: NavController) {

    val context = LocalContext.current
    val comingSoon: (String) -> Unit = { feature ->
        Toast.makeText(context, "$feature is coming soon", Toast.LENGTH_SHORT).show()
    }
    val c = CtiTheme.colors
    var myRfqs by remember { mutableStateOf<List<RFQ>?>(null) }
    val unreadChats by rememberUnreadChats(asSupplier = false)

    // Read-only counts for the KPI strip (same query My RFQs uses).
    LaunchedEffect(Unit) {
        FirebaseRepository.getMyRFQs { myRfqs = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {

        DashboardHeader(
            title = "Buyer Dashboard",
            navController = navController,
            showUserName = true,
            supplier = false
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiTile(myRfqs?.size, "RFQs posted", Icons.Filled.Description, c.accentOnSurface, Modifier.weight(1f).enterAnimation(0)) {
                navController.navigate("my_rfqs")
            }
            KpiTile(
                myRfqs?.count { it.status.equals("Open", true) }, "Open RFQs", Icons.Filled.Schedule,
                c.status.pending.content, Modifier.weight(1f).enterAnimation(1)
            ) { navController.navigate("my_rfqs") }
            KpiTile(
                myRfqs?.sumOf { it.interestedSuppliers.size }, "Shops interested", Icons.Filled.Storefront,
                c.status.accepted.content, Modifier.weight(1f).enterAnimation(2)
            ) { navController.navigate("my_rfqs") }
        }

        Spacer(modifier = Modifier.height(16.dp))

        GradientCard(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .enterAnimation(3),
            onClick = { navController.navigate("post_job") }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Need a part made?", style = MaterialTheme.typography.titleLarge, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Post a drawing and get quotes from machine shops near you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkDim
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(accentBrush()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, "Post new job", tint = c.onAccent, modifier = Modifier.size(28.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionHeader("Your workspace", Modifier.padding(horizontal = 20.dp))
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile(
                    "Post new job", "Upload a drawing", Icons.Filled.UploadFile,
                    Modifier.weight(1f).enterAnimation(4), highlighted = true
                ) { navController.navigate("post_job") }
                DashboardTile(
                    "My RFQs", myRfqs?.let { "${it.size} posted" } ?: "Quotes and drawings", Icons.AutoMirrored.Filled.List,
                    Modifier.weight(1f).enterAnimation(5)
                ) { navController.navigate("my_rfqs") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile("Orders", "Track production", Icons.Filled.LocalShipping, Modifier.weight(1f).enterAnimation(6)) { navController.navigate("orders/buyer") }
                DashboardTile("Saved suppliers", "Your shortlist", Icons.Filled.Bookmark, Modifier.weight(1f).enterAnimation(7), soon = true) { comingSoon("Saved Suppliers") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DashboardTile("Browse suppliers", "Shops near you", Icons.Filled.Storefront, Modifier.weight(1f).enterAnimation(8), soon = true) { comingSoon("Browse Suppliers") }
                DashboardTile("Messages", "Chats with shops", Icons.Filled.Chat, Modifier.weight(1f).enterAnimation(9), badgeCount = unreadChats) { navController.navigate("messages/buyer") }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Live unread-chat count for the Messages tile badge: a single snapshot listener on the user's
 * chats (see [ChatRepository.listenUnreadCount]); removed when the dashboard leaves composition.
 */
@Composable
fun rememberUnreadChats(asSupplier: Boolean): State<Int> {
    val count = remember { mutableIntStateOf(0) }
    DisposableEffect(asSupplier) {
        val reg = ChatRepository.listenUnreadCount(asSupplier) { count.intValue = it }
        onDispose { reg?.remove() }
    }
    return count
}
