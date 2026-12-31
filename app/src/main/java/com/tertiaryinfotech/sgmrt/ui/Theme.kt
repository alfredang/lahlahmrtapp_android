package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * LahLah Ember, the look the LahLah apps share: warm paper, white cards, dark ink and one ember accent.
 * The app is light only. Change the look here, not inline.
 */
object Ember {
    val Background = Color(0xFFF3F1EB)
    val Card = Color(0xFFFFFFFF)
    val Hairline = Color(0xFFE4E0D6)

    /** A pale ember wash behind a highlighted item. */
    val Selected = Color(0xFFFBE3D7)
    val Ink = Color(0xFF1C1B19)
    val Muted = Color(0xFF6B6961)

    /** The brand ember, for fills. Text on it is [Ink]: white is too faint. */
    val Fill = Color(0xFFE8743B)

    /** Ember for text, icons and controls. */
    val Accent = Color(0xFFB24A18)
    val Good = Color(0xFF24803A)
}

private val EmberColors = lightColorScheme(
    primary = Ember.Accent,
    onPrimary = Color.White,
    primaryContainer = Ember.Selected,
    onPrimaryContainer = Ember.Ink,
    secondary = Ember.Muted,
    onSecondary = Color.White,
    secondaryContainer = Ember.Selected,
    onSecondaryContainer = Ember.Accent,
    tertiary = Ember.Good,
    background = Ember.Background,
    onBackground = Ember.Ink,
    surface = Ember.Card,
    onSurface = Ember.Ink,
    surfaceVariant = Ember.Background,
    onSurfaceVariant = Ember.Muted,
    surfaceTint = Ember.Card,
    surfaceContainerLowest = Ember.Card,
    surfaceContainerLow = Ember.Card,
    surfaceContainer = Ember.Card,
    surfaceContainerHigh = Ember.Card,
    surfaceContainerHighest = Ember.Card,
    outline = Ember.Muted,
    outlineVariant = Ember.Hairline,
)

@Composable
fun SGMRTTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EmberColors, content = content)
}

/** The one card surface: white, 18dp corners and a hairline. */
@Composable
fun PaperCard(modifier: Modifier = Modifier, spacing: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Ember.Card, contentColor = Ember.Ink),
        border = BorderStroke(1.dp, Ember.Hairline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

/** The main action: ember fill with dark text. */
@Composable
fun EmberButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ember.Fill, contentColor = Ember.Ink),
    ) { content() }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
}
