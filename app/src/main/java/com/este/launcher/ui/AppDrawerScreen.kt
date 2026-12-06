package com.este.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.este.launcher.data.AppEntry
import com.este.launcher.data.LauncherSettings
import com.este.launcher.ui.theme.LocalLauncherColors

@Composable
fun AppDrawerScreen(
    apps: List<AppEntry>,
    searchQuery: String,
    settings: LauncherSettings,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = LocalLauncherColors.current
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val textAlign = settings.homeAlignment.toTextAlign()
    val shadow = remember(colors.useTextShadow) {
        if (colors.useTextShadow) {
            Shadow(color = Color(0xAA000000), offset = Offset(0f, 2f), blurRadius = 8f)
        } else {
            null
        }
    }

    val itemTextStyle = remember(settings.textSize, colors.textPrimary, shadow) {
        TextStyle(
            fontSize = (21f * settings.textSize.scale).sp,
            fontWeight = FontWeight.Normal,
            color = colors.textPrimary,
            shadow = shadow,
        )
    }

    val searchTextStyle = remember(settings.textSize, colors.textPrimary, shadow) {
        TextStyle(
            fontSize = (20f * settings.textSize.scale).sp,
            color = colors.textPrimary,
            shadow = shadow,
        )
    }

    val placeholderTextStyle = remember(settings.textSize, colors.textSecondary, shadow) {
        TextStyle(
            fontSize = (20f * settings.textSize.scale).sp,
            color = colors.textSecondary,
            shadow = shadow,
        )
    }

    // Non-interfering NestedScrollConnection:
    // - Never fights LazyColumn's own vertical scroll or fling velocity tracker
    // - Dismisses keyboard smoothly when scrolling down through the app list
    // - Closes drawer only when overscrolling downward past the very top of the list
    val drawerNestedScroll = remember(keyboardController, onCloseDrawer) {
        object : NestedScrollConnection {
            private var topOverscroll = 0f
            private var keyboardDismissed = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (available.y < -12f && !keyboardDismissed) {
                        keyboardDismissed = true
                        keyboardController?.hide()
                    }
                    if (available.y < 0f) {
                        topOverscroll = 0f
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && consumed.y == 0f) {
                    topOverscroll += available.y
                    if (topOverscroll > 160f) {
                        topOverscroll = 0f
                        keyboardController?.hide()
                        onCloseDrawer()
                    }
                } else if (consumed.y != 0f) {
                    topOverscroll = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                topOverscroll = 0f
                keyboardDismissed = false
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(settings.autoOpenKeyboard) {
        if (settings.autoOpenKeyboard) {
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Minimalist search header; dragging down on header dismisses drawer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var drag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = { drag = 0f },
                        onVerticalDrag = { _, amount ->
                            drag += amount
                            if (drag > 90f) {
                                drag = 0f
                                keyboardController?.hide()
                                onCloseDrawer()
                            }
                        },
                    )
                }
                .padding(start = 28.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search apps...",
                        style = placeholderTextStyle,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = searchTextStyle,
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            keyboardController?.hide()
                            onSubmitSearch()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }

            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = colors.textSecondary,
                    )
                }
            }

            IconButton(
                onClick = {
                    keyboardController?.hide()
                    onOpenSettings()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = colors.textSecondary,
                )
            }
        }

        HorizontalDivider(
            color = colors.divider.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 24.dp),
        )

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "No apps found" else "No matches for \"$searchQuery\"",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = colors.textSecondary,
                        shadow = shadow,
                    ),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(drawerNestedScroll),
            ) {
                items(
                    items = apps,
                    key = { it.id },
                    contentType = { "app_row" },
                ) { app ->
                    DrawerAppRow(
                        app = app,
                        textStyle = itemTextStyle,
                        textAlign = textAlign,
                        workBadgeColor = colors.textSecondary,
                        onClick = {
                            keyboardController?.hide()
                            onAppClick(app)
                        },
                        onLongClick = {
                            keyboardController?.hide()
                            onAppLongClick(app)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppEntry,
    textStyle: TextStyle,
    textAlign: TextAlign,
    workBadgeColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = app.displayLabel,
            style = textStyle,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (app.isWorkProfile) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "work",
                style = MaterialTheme.typography.labelMedium,
                color = workBadgeColor,
            )
        }
    }
}
