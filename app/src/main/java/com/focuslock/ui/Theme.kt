package com.focuslock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Mist = Color(0xFFE9F0EE)
private val Spruce = Color(0xFF1E5147)
private val Ink = Color(0xFF14302B)
private val Marigold = Color(0xFFF0AE2E)

/** primary fills the tank, surfaceVariant is the empty tank, tertiary is the one main action. */
private val LightColors = lightColorScheme(
    primary = Spruce, onPrimary = Color.White,
    background = Mist, onBackground = Ink, surface = Mist, onSurface = Ink,
    surfaceVariant = Color(0xFFCFDEDA), onSurfaceVariant = Color(0xFF48605A),
    tertiary = Marigold, onTertiary = Ink, error = Color(0xFFA63D2A),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF5BA896), onPrimary = Color(0xFF0B1A17),
    background = Color(0xFF10231F), onBackground = Color(0xFFE4EFEB),
    surface = Color(0xFF10231F), onSurface = Color(0xFFE4EFEB),
    surfaceVariant = Color(0xFF1F3F38), onSurfaceVariant = Color(0xFFA9C0BA),
    tertiary = Marigold, onTertiary = Ink, error = Color(0xFFF0927E),
)

@Composable
fun FocusLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    }
}

@Composable
fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) = Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
    ),
    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
) { Text(text, fontSize = 18.sp, fontWeight = FontWeight.Medium) }

/** A secondary screen: a way back, a title, then its content. */
@Composable
fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
        TextButton(onBack, contentPadding = ButtonDefaults.TextButtonContentPadding) { Text("Back", fontSize = 16.sp) }
        Text(
            title, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        content()
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) = Text(
    text, modifier, fontSize = 16.sp, lineHeight = 23.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
)
