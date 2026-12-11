package com.studia.tracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studia.tracker.ui.theme.Palette

@Composable
fun WelcomeScreen(busy: Boolean, onGoogle: () -> Unit, onSkip: () -> Unit) {
    val a = Palette.Indigo
    val b = Palette.Blush
    val c = Palette.Peach
    val glass = Palette.Glass
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(260.dp)) {
                drawCircle(glass, radius = size.minDimension / 2)
                drawCircle(b, radius = size.minDimension * 0.26f, center = Offset(size.width * 0.35f, size.height * 0.4f))
                drawCircle(c, radius = size.minDimension * 0.18f, center = Offset(size.width * 0.68f, size.height * 0.62f))
                drawCircle(a, radius = size.minDimension * 0.09f, center = Offset(size.width * 0.7f, size.height * 0.28f))
            }
            Text("📚", fontSize = 64.sp)
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Palette.Indigo.copy(alpha = 0.8f), fontWeight = FontWeight.Normal)) { append("Study a little,\n") }
                withStyle(SpanStyle(color = Palette.Ink)) { append("every day.") }
            },
            style = MaterialTheme.typography.displayLarge,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Plan your weekly study slots, get gentle reminders, and watch your streak grow.",
            style = MaterialTheme.typography.bodyLarge, color = Palette.Muted,
        )
        Spacer(Modifier.height(28.dp))
        GoogleButton(busy, "Continue with Google", onGoogle, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Pill("Start without an account", style = PillStyle.Glass, height = 50.dp, modifier = Modifier.fillMaxWidth(), onClick = if (busy) null else onSkip)
        Spacer(Modifier.height(10.dp))
        CenteredText("Without an account your data stays on this phone. You can back it up with Google later.", Modifier.fillMaxWidth())
    }
}
