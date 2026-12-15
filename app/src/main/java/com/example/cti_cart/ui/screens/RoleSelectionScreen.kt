package com.example.cti_cart.ui.screens


import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.model.User
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.LineArt
import com.example.cti_cart.ui.designsystem.LineArtImage
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.RoleBadge
import com.example.cti_cart.ui.designsystem.Wordmark
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.RoleTheme

@Composable
fun RoleSelectionScreen(navController: NavController) {

    val context = LocalContext.current
    val c = CtiTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {

        Spacer(modifier = Modifier.height(16.dp))
        Wordmark(c.accentOnSurface)
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "How will you use the app?",
            style = MaterialTheme.typography.headlineMedium,
            color = c.ink
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick a role to continue. You can switch any time from the dashboard menu.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.inkDim
        )

        Spacer(modifier = Modifier.height(24.dp))

        RoleTheme(supplier = true) {
            RoleCard(
                title = "I own machines",
                description = "List your VMC, HMC and turning capacity and quote on RFQs near you.",
                cta = "Continue as machine owner",
                art = LineArts.lathe,
                supplier = true,
                modifier = Modifier.enterAnimation(0),
                onClick = {
                    saveRoleAndNavigate(User.ROLE_SUPPLIER, navController, context)
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        RoleTheme(supplier = false) {
            RoleCard(
                title = "I need parts made",
                description = "Post a drawing as an RFQ and compare quotes from nearby machine shops.",
                cta = "Continue as job provider",
                art = LineArts.drawing,
                supplier = false,
                modifier = Modifier.enterAnimation(1),
                onClick = {
                    saveRoleAndNavigate(User.ROLE_BUYER, navController, context)
                }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun RoleCard(
    title: String,
    description: String,
    cta: String,
    art: LineArt,
    supplier: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = CtiTheme.colors
    CtiCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 16.dp
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(c.accent.copy(alpha = if (c.isDark) 0.16f else 0.08f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            LineArtImage(
                art,
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(300f / 220f)
                    .padding(12.dp),
                stroke = c.inkDim,
                accent = c.accentOnSurface,
                animate = true
            )
        }
        Spacer(Modifier.height(14.dp))
        RoleBadge(supplier)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(description, style = MaterialTheme.typography.bodyMedium, color = c.inkDim)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(cta, style = MaterialTheme.typography.labelLarge, color = c.accentOnSurface)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.accentOnSurface, modifier = Modifier.size(18.dp))
        }
    }
}

fun saveRoleAndNavigate(
    role: String,
    navController: NavController,
    context: android.content.Context
) {
    FirebaseRepository.saveUserRole(
        role = role,
        onSuccess = {
            navController.navigate(dashboardRouteForRole(role)) {
                popUpTo("role") { inclusive = true }
            }
        },
        onFailure = { error ->
            Toast.makeText(
                context,
                "Could not save role: ${error.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    )
}
