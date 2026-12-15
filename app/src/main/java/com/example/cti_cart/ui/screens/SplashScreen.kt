package com.example.cti_cart.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.cti_cart.data.FirebaseRepository
import com.example.cti_cart.ui.designsystem.CtiButton
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.CtiButtonStyle
import com.example.cti_cart.ui.designsystem.LineArt
import com.example.cti_cart.ui.designsystem.LineArts
import com.example.cti_cart.ui.designsystem.LogoWordmarkChip
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.White


data class OnboardingPage(
    val art: LineArt,
    val title: String,
    val subtitle: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SplashScreen(navController: NavController) {

    val user = FirebaseRepository.auth.currentUser

    LaunchedEffect(Unit) {
        delay(800)

        if (user != null) {
            navigateAfterAuth(navController, "splash")
        }
    }

    val pages = listOf(
        OnboardingPage(
            LineArts.vmc,
            "CNC Job Marketplace",
            "Find machining capacity near you"
        ),
        OnboardingPage(
            LineArts.drawing,
            "Post Jobs Easily",
            "Connect with verified CNC vendors"
        ),
        OnboardingPage(
            LineArts.growth,
            "Grow Your Business",
            "Increase machine utilization"
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val c = CtiTheme.colors

    val goToWelcome = {
        navController.navigate("welcome") {
            popUpTo("splash") { inclusive = true }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .navigationBarsPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->

            Column(modifier = Modifier.fillMaxSize()) {
                GlassHero(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                ) {
                    HeroArt(
                        pages[page].art,
                        Modifier
                            .align(Alignment.Center)
                            .padding(top = 48.dp)
                            .fillMaxWidth(0.82f)
                            .aspectRatio(300f / 220f),
                        animate = pagerState.currentPage == page
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    pages[page].title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.ink,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    pages[page].subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.inkDim,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }
        }

        // Page dots + button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    val selected = pagerState.currentPage == i
                    val w by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(w)
                            .clip(CircleShape)
                            .background(if (selected) c.accent else c.hairline)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val page = pagerState.currentPage
            CtiButton(
                text = if (page == pages.lastIndex) "Get started" else "Next",
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = {
                    if (page == pages.lastIndex) {
                        goToWelcome()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(page + 1)
                        }
                    }
                }
            )
        }
    }

    // Wordmark + Skip over the hero
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoWordmarkChip()
        Spacer(Modifier.weight(1f))
        if (pagerState.currentPage != pages.lastIndex) {
            TextButton(onClick = goToWelcome) {
                Text("Skip", color = c.accentOnSurface, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
}
