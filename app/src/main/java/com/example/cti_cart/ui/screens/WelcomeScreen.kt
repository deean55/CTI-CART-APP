package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.SpecChip
import com.example.cti_cart.ui.designsystem.LogoWordmarkChip
import com.example.cti_cart.ui.designsystem.ctiSurface
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.White

@Composable
fun WelcomeScreen(navController: NavController) {
    val c = CtiTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
    ) {
        GlassHero(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.56f),
            bottomRadius = 0.dp
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                LogoWordmarkChip()
                Spacer(Modifier.weight(1f))
                HeroArt(
                    LineArts.vmc,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(300f / 220f)
                        .padding(horizontal = 12.dp)
                )
                Spacer(Modifier.weight(1.4f))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp)
                .ctiSurface(androidx.compose.foundation.shape.RoundedCornerShape(32.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .enterAnimation()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("VMC", "HMC", "Turning").forEach {
                    SpecChip(it, tone = c.status.negotiation)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Get precision parts made, faster.",
                style = MaterialTheme.typography.headlineLarge,
                color = c.ink
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Post a drawing and compare quotes from verified machine shops near you.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.inkDim
            )
            Spacer(Modifier.height(28.dp))

            CtiButton(
                text = "Log in",
                icon = Icons.AutoMirrored.Filled.Login,
                onClick = { navController.navigate("login") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            CtiButton(
                text = "Create account",
                style = CtiButtonStyle.Secondary,
                onClick = { navController.navigate("register") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
