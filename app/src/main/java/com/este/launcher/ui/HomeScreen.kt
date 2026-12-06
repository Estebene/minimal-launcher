package com.este.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.este.launcher.data.AppEntry
import com.este.launcher.data.HomeAlignment
import com.este.launcher.data.LauncherSettings
import com.este.launcher.ui.theme.LocalLauncherColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    favorites: List<AppEntry>,
    settings: LauncherSettings,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
) {
    val colors = LocalLauncherColors.current
    val horizontalAlignment = settings.homeAlignment.toHorizontalAlignment()
    val textAlign = settings.homeAlignment.toTextAlign()
    val shadow = if (colors.useTextShadow) {
        Shadow(color = Color(0xAA000000), offset = Offset(0f, 2f), blurRadius = 8f)
    } else {
        null
    }

    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onDragEnd = { cumulativeDrag = 0f },
                    onDragCancel = { cumulativeDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                        // Swipe up opens app drawer cleanly
                        if (cumulativeDrag < -80f) {
                            cumulativeDrag = 0f
                            onOpenDrawer()
                        }
                    },
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onOpenSettings,
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = horizontalAlignment,
        ) {
            if (settings.showClockAndDate) {
                Spacer(modifier = Modifier.height(28.dp))
                ClockAndDateHeader(
                    use24Hour = settings.use24HourClock,
                    alignment = horizontalAlignment,
                    textAlign = textAlign,
                    textScale = settings.textSize.scale,
                    shadow = shadow,
                    onClockClick = onClockClick,
                    onDateClick = onDateClick,
                )
            }

            // Center/lower-third favorite apps block — ergonomic thumb reach like Olauncher
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = horizontalAlignment,
            ) {
                favorites.forEach { app ->
                    Text(
                        text = app.displayLabel,
                        style = TextStyle(
                            fontSize = (24f * settings.textSize.scale).sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textPrimary,
                            shadow = shadow,
                        ),
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) },
                            )
                            .padding(vertical = 11.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClockAndDateHeader(
    use24Hour: Boolean,
    alignment: Alignment.Horizontal,
    textAlign: TextAlign,
    textScale: Float,
    shadow: Shadow?,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
) {
    val colors = LocalLauncherColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            // Sleep right up to the next minute boundary
            val remainder = 60_000L - (current % 60_000L)
            delay(remainder.coerceAtLeast(1_000L))
        }
    }

    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val datePattern = "EEE, MMM d"
    val timeText = remember(nowMillis, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis, datePattern) {
        SimpleDateFormat(datePattern, Locale.getDefault()).format(Date(nowMillis))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment,
    ) {
        Text(
            text = timeText,
            style = TextStyle(
                fontSize = (46f * textScale).sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
                color = colors.textPrimary,
                shadow = shadow,
            ),
            textAlign = textAlign,
            modifier = Modifier.combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
            ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateText,
            style = TextStyle(
                fontSize = (15f * textScale).sp,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                shadow = shadow,
            ),
            textAlign = textAlign,
            modifier = Modifier.combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDateClick,
            ),
        )
    }
}

internal fun HomeAlignment.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    HomeAlignment.LEFT -> Alignment.Start
    HomeAlignment.CENTER -> Alignment.CenterHorizontally
    HomeAlignment.RIGHT -> Alignment.End
}

internal fun HomeAlignment.toTextAlign(): TextAlign = when (this) {
    HomeAlignment.LEFT -> TextAlign.Start
    HomeAlignment.CENTER -> TextAlign.Center
    HomeAlignment.RIGHT -> TextAlign.End
}
