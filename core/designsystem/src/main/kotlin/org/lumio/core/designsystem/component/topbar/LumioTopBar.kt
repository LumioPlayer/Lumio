package org.lumio.core.designsystem.component.topbar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.theme.LumioTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LumioTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showLogo: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    onTitleLongClick: (() -> Unit)? = null,
    isSearchActive: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSearchActiveChange: (Boolean) -> Unit = {},
    searchPlaceholder: String = "Search...",
    onSearchImeAction: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        titleContentColor = LumioTheme.colors.onSurface,
        navigationIconContentColor = LumioTheme.colors.onSurface,
        actionIconContentColor = LumioTheme.colors.onSurfaceVariant,
    ),
    windowInsets: androidx.compose.foundation.layout.WindowInsets = TopAppBarDefaults.windowInsets,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(LumioTheme.colors.background),
    ) {
        AnimatedContent(
            targetState = isSearchActive,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(150))
        },
        label = "LumioTopBarModeAnimation",
    ) { searchActive ->
        if (searchActive) {
            val focusRequester = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }

            TopAppBar(
                title = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = searchPlaceholder,
                                style = LumioTheme.typography.bodyLarge,
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            singleLine = true,
                            textStyle = LumioTheme.typography.bodyLarge.copy(
                                color = LumioTheme.colors.onSurface,
                                fontWeight = FontWeight.Medium,
                            ),
                            cursorBrush = SolidColor(LumioTheme.colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    onSearchImeAction?.invoke()
                                },
                            ),
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onSearchActiveChange(false)
                            onSearchQueryChange("")
                            keyboardController?.hide()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close search",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
                actions = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear query",
                                tint = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = colors,
                windowInsets = windowInsets,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (onTitleLongClick != null || onTitleClick != null) {
                            Modifier.combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTitleClick?.invoke() },
                                onLongClick = { onTitleLongClick?.invoke() },
                            )
                        } else Modifier,
                    ) {
                        if (showLogo || (title == "Lumio" && onBackClick == null)) {
                            LumioLogo(
                                size = 24.dp,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                        }
                        Column {
                            AnimatedContent(
                                targetState = title,
                                transitionSpec = {
                                    (slideInHorizontally(animationSpec = tween(180, easing = FastOutSlowInEasing)) { it / 8 } +
                                        fadeIn(animationSpec = tween(180)))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = tween(150, easing = FastOutSlowInEasing)) { -it / 8 } +
                                                fadeOut(animationSpec = tween(150)),
                                        )
                                        .using(SizeTransform(clip = false))
                                },
                                label = "TopBarTitleAnimation",
                            ) { targetTitle ->
                                Text(
                                    text = targetTitle,
                                    style = LumioTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                    ),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!subtitle.isNullOrBlank()) {
                                AnimatedContent(
                                    targetState = subtitle,
                                    transitionSpec = {
                                        (slideInHorizontally(animationSpec = tween(180, easing = FastOutSlowInEasing)) { it / 8 } +
                                            fadeIn(animationSpec = tween(180)))
                                            .togetherWith(
                                                slideOutHorizontally(animationSpec = tween(150, easing = FastOutSlowInEasing)) { -it / 8 } +
                                                    fadeOut(animationSpec = tween(150)),
                                            )
                                            .using(SizeTransform(clip = false))
                                    },
                                    label = "TopBarSubtitleAnimation",
                                ) { targetSubtitle ->
                                    Text(
                                        text = targetSubtitle,
                                        style = LumioTheme.typography.bodyMedium,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    AnimatedVisibility(
                        visible = onBackClick != null,
                        enter = fadeIn(tween(160)) + expandHorizontally(tween(160)),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120)),
                    ) {
                        if (onBackClick != null) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = LumioTheme.colors.onSurface,
                                )
                            }
                        }
                    }
                },
                actions = actions,
                colors = colors,
                windowInsets = windowInsets,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    HorizontalDivider(
        thickness = 0.5.dp,
        color = LumioTheme.colors.outlineVariant,
    )
}
}
