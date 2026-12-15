package com.example.cti_cart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cti_cart.ui.designsystem.CtiCard
import com.example.cti_cart.ui.designsystem.glassScreen
import com.example.cti_cart.ui.designsystem.GlassTokens
import com.example.cti_cart.ui.designsystem.goldBorder
import com.example.cti_cart.ui.designsystem.CtiIconButton
import com.example.cti_cart.ui.designsystem.LineArt
import com.example.cti_cart.ui.designsystem.LineArtImage
import com.example.cti_cart.ui.designsystem.Wordmark
import com.example.cti_cart.ui.designsystem.enterAnimation
import com.example.cti_cart.ui.theme.CtiTheme
import com.example.cti_cart.ui.theme.NumberText

/** Gold-washed glass hero with a gold edge, used on onboarding, welcome and auth headers. */
@Composable
fun GlassHero(
    modifier: Modifier = Modifier,
    bottomRadius: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(bottomStart = bottomRadius, bottomEnd = bottomRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(GlassTokens.HeroFill, shape)
            .goldBorder(shape, 1.2.dp, hero = true)
    ) {
        content()
    }
}

/** Line art drawn in cream with gold accents on the glass hero. */
@Composable
fun HeroArt(art: LineArt, modifier: Modifier = Modifier, animate: Boolean = true) {
    val c = CtiTheme.colors
    LineArtImage(art, modifier, stroke = c.ink, accent = c.accent, strokeWidthDp = 1.8f, animate = animate)
}

/**
 * Shared layout for Login / Register / OTP: gradient header with back button,
 * wordmark and title, then a raised card holding the form.
 */
@Composable
fun AuthScaffold(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val c = CtiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .glassScreen()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
    ) {
        GlassHero(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 56.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        CtiIconButton(
                            Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack,
                            tint = c.accentOnSurface
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Wordmark(c.ink, size = MaterialTheme.typography.titleSmall.fontSize)
                }
                Spacer(Modifier.height(28.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.inkDim)
            }
        }
        CtiCard(
            modifier = Modifier
                .offset(y = (-32).dp)
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .enterAnimation(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = 20.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .offset(y = (-16).dp)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { footer() }
    }
}

/** "or" divider between primary and alternative sign-in options. */
@Composable
fun OrDivider(text: String = "or") {
    val c = CtiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = c.hairline)
        Text(text, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelMedium, color = c.inkMute)
        HorizontalDivider(Modifier.weight(1f), color = c.hairline)
    }
}

/** Six-box OTP input backed by a single text field. */
@Composable
fun OtpBoxes(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int = 6,
    modifier: Modifier = Modifier
) {
    val c = CtiTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(length) { i ->
                    val char = value.getOrNull(i)?.toString() ?: ""
                    val active = i == value.length
                    Box(
                        Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (char.isNotEmpty()) c.accent.copy(alpha = 0.08f) else c.surface)
                            .border(
                                if (active) 2.dp else 1.dp,
                                if (active) c.accentOnSurface else c.hairline,
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(char, style = NumberText.kpi.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize), color = c.ink, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    )
}

