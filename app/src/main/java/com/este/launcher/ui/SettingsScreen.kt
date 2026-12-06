package com.este.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.este.launcher.data.AppEntry
import com.este.launcher.data.HomeAlignment
import com.este.launcher.data.LauncherSettings
import com.este.launcher.data.LauncherThemeMode
import com.este.launcher.data.TextSizePreset
import com.este.launcher.ui.theme.LocalLauncherColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<AppEntry>,
    renamedApps: List<AppEntry>,
    onBack: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onThemeModeChange: (LauncherThemeMode) -> Unit,
    onAlignmentChange: (HomeAlignment) -> Unit,
    onTextSizeChange: (TextSizePreset) -> Unit,
    onShowClockChange: (Boolean) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onAutoOpenKeyboardChange: (Boolean) -> Unit,
    onAutoLaunchChange: (Boolean) -> Unit,
    onLaunchHiddenApp: (AppEntry) -> Unit,
    onUnhideApp: (AppEntry) -> Unit,
    onRenameAppClick: (AppEntry) -> Unit,
    onResetAppName: (AppEntry) -> Unit,
) {
    val colors = LocalLauncherColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (settings.themeMode == LauncherThemeMode.WALLPAPER) colors.surface else colors.background
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
            )
        }

        HorizontalDivider(color = colors.divider)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            // Default launcher button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDefaultHomeSettings)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Set as default launcher",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Open Android Home app settings",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader("APPEARANCE")

            SettingLabel("Theme")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LauncherThemeMode.entries.forEach { mode ->
                    ChoiceChip(
                        label = mode.label,
                        selected = settings.themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            SettingLabel("Text alignment")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeAlignment.entries.forEach { alignment ->
                    ChoiceChip(
                        label = alignment.label,
                        selected = settings.homeAlignment == alignment,
                        onClick = { onAlignmentChange(alignment) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            SettingLabel("Text size")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextSizePreset.entries.forEach { size ->
                    ChoiceChip(
                        label = size.label,
                        selected = settings.textSize == size,
                        onClick = { onTextSizeChange(size) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            ToggleRow(
                title = "Show clock & date",
                subtitle = "Tap clock for alarms, date for calendar",
                checked = settings.showClockAndDate,
                onCheckedChange = onShowClockChange,
            )
            if (settings.showClockAndDate) {
                ToggleRow(
                    title = "24-hour clock",
                    subtitle = null,
                    checked = settings.use24HourClock,
                    onCheckedChange = onUse24HourChange,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader("APP DRAWER")
            ToggleRow(
                title = "Auto-open keyboard",
                subtitle = "Start typing immediately when swiping up",
                checked = settings.autoOpenKeyboard,
                onCheckedChange = onAutoOpenKeyboardChange,
            )
            ToggleRow(
                title = "Auto-launch single match",
                subtitle = "Open app automatically when search narrows to 1 result",
                checked = settings.autoLaunchSingleMatch,
                onCheckedChange = onAutoLaunchChange,
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader("HIDDEN APPS (${hiddenApps.size})")
            if (hiddenApps.isEmpty()) {
                Text(
                    text = "Long-press any app in the drawer to hide it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                hiddenApps.forEach { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchHiddenApp(app) }
                            .padding(vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Tap to open",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        TextButton(onClick = { onUnhideApp(app) }) {
                            Text("Unhide")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader("RENAMED APPS (${renamedApps.size})")
            if (renamedApps.isEmpty()) {
                Text(
                    text = "Long-press any app to give it a custom name.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                renamedApps.forEach { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRenameAppClick(app) }
                            .padding(vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = app.originalLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        TextButton(onClick = { onResetAppName(app) }) {
                            Text("Reset")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalLauncherColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = colors.textSecondary,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
private fun SettingLabel(title: String) {
    val colors = LocalLauncherColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalLauncherColors.current
    val shape = RoundedCornerShape(20.dp)
    val bg = if (selected) colors.textPrimary else colors.surface
    val fg = if (selected) colors.background else colors.textPrimary
    val borderColor = if (selected) colors.textPrimary else colors.divider

    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        ),
        color = fg,
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalLauncherColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
