package com.example.ALin.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

@Composable
fun <T> AlinAnimatedListItem(
    index: Int,
    modifier: Modifier = Modifier,
    delayPerItem: Int = 50,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(index.toLong() * delayPerItem)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)) +
                slideInVertically(
                    animationSpec = tween(400, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 3 }
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                slideOutVertically(
                    animationSpec = tween(200),
                    targetOffsetY = { -it / 4 }
                )
    ) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun AlinFadeInContent(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    durationMillis: Int = 400,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis)),
        exit = fadeOut(animationSpec = tween(200))
    ) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun AlinSlideInContent(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    durationMillis: Int = 400,
    fromBottom: Boolean = true,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis)) +
                slideInVertically(
                    animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
                    initialOffsetY = { if (fromBottom) it / 2 else -it / 2 }
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                slideOutVertically(
                    animationSpec = tween(200),
                    targetOffsetY = { if (fromBottom) -it / 4 else it / 4 }
                )
    ) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun AlinScaleInContent(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    durationMillis: Int = 400,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis)) +
                scaleIn(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    initialScale = 0.8f
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                scaleOut(animationSpec = tween(200), targetScale = 0.9f)
    ) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun AlinPageTransition(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)) +
                slideInVertically(
                    animationSpec = tween(400, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 5 }
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                slideOutVertically(
                    animationSpec = tween(200),
                    targetOffsetY = { it / 5 }
                ),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
fun AlinExpandCollapse(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            expandFrom = Alignment.Top
        ) + fadeIn(animationSpec = tween(300)),
        exit = shrinkVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = tween(200)),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
fun AlinStaggeredColumn(
    modifier: Modifier = Modifier,
    delayPerItem: Int = 50,
    visible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)) +
                slideInVertically(
                    animationSpec = tween(400, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 4 }
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                slideOutVertically(
                    animationSpec = tween(200),
                    targetOffsetY = { -it / 4 }
                )
    ) {
        Column(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun AlinStaggeredRow(
    modifier: Modifier = Modifier,
    delayPerItem: Int = 50,
    visible: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)) +
                slideInHorizontally(
                    animationSpec = tween(400, easing = FastOutSlowInEasing),
                    initialOffsetX = { it / 4 }
                ),
        exit = fadeOut(animationSpec = tween(200)) +
                slideOutHorizontally(
                    animationSpec = tween(200),
                    targetOffsetX = { -it / 4 }
                )
    ) {
        Row(modifier = modifier) {
            content()
        }
    }
}
