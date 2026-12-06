package com.este.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.este.launcher.data.AppEntry
import com.este.launcher.ui.theme.LocalLauncherColors

@Composable
fun AppActionsDialog(
    app: AppEntry,
    isFromHomeFavorites: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRenameClick: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val colors = LocalLauncherColors.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            contentColor = colors.textPrimary,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    if (!app.customLabel.isNullOrBlank() && app.customLabel != app.originalLabel) {
                        Text(
                            text = "Original: ${app.originalLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    if (app.isWorkProfile) {
                        Text(
                            text = "Work profile",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.divider)

                ActionRow(
                    label = if (app.isFavorite) "Remove from Home" else "Add to Home",
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    },
                )

                if (isFromHomeFavorites && canMoveUp) {
                    ActionRow(
                        label = "Move up",
                        onClick = {
                            onMoveUp()
                            onDismiss()
                        },
                    )
                }

                if (isFromHomeFavorites && canMoveDown) {
                    ActionRow(
                        label = "Move down",
                        onClick = {
                            onMoveDown()
                            onDismiss()
                        },
                    )
                }

                ActionRow(
                    label = "Rename",
                    onClick = {
                        onDismiss()
                        onRenameClick()
                    },
                )

                ActionRow(
                    label = if (app.isHidden) "Unhide app" else "Hide app",
                    onClick = {
                        onToggleHidden()
                        onDismiss()
                    },
                )

                HorizontalDivider(color = colors.divider)

                ActionRow(
                    label = "App info",
                    onClick = {
                        onAppInfo()
                        onDismiss()
                    },
                )

                ActionRow(
                    label = "Uninstall",
                    onClick = {
                        onUninstall()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalLauncherColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
    }
}

@Composable
fun RenameAppDialog(
    app: AppEntry,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var text by remember(app.id) { mutableStateOf(app.displayLabel) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Rename app")
        },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(64) },
                    singleLine = true,
                    placeholder = { Text(app.originalLabel) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val trimmed = text.trim()
                            onConfirm(if (trimmed == app.originalLabel) null else trimmed)
                            onDismiss()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    onConfirm(if (trimmed == app.originalLabel) null else trimmed)
                    onDismiss()
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (!app.customLabel.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            onConfirm(null)
                            onDismiss()
                        }
                    ) {
                        Text("Reset")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
