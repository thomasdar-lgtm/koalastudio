package com.koala.studio

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val Navy = Color(0xFF00071A)
val Carte = Color(0xFF101C38)
val Trait = Color(0xFF253661)
val Yellow = Color(0xFFFFD23F)
val Rouge = Color(0xFFFF6B75)
val Vert = Color(0xFF4FE3C1)
val Bleu = Color(0xFF6FD3FF)
val Gris = Color(0xFFA9B5CF)
val Doux = Color(0xFFC9D3EA)

val Raleway = FontFamily(
    Font(R.font.raleway_medium, FontWeight.Medium),
    Font(R.font.raleway_medium, FontWeight.Normal),
    Font(R.font.raleway_bold, FontWeight.Bold),
    Font(R.font.raleway_black, FontWeight.Black),
)

val Fond = Brush.verticalGradient(listOf(Navy, Color(0xFF0A1630), Navy))

@Composable
fun KoalastudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Yellow, onPrimary = Navy, background = Navy, surface = Carte)) {
        // Raleway avec chiffres alignés (lnum)
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle(fontFamily = Raleway, fontWeight = FontWeight.Medium, color = Color.White, fontFeatureSettings = "lnum")
        ) { content() }
    }
}
