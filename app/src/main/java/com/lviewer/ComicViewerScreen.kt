package com.lviewer

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun ComicViewerScreen(
    getPageBitmap: (Int) -> Bitmap?,
    currentPageIndex: Int,
    totalPages: Int,
    isLoading: Boolean,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTopBar by remember { mutableStateOf(false) }
    var showIndicator by remember { mutableStateOf(true) }

    LaunchedEffect(currentPageIndex) {
        showIndicator = true
        delay(3000)
        showIndicator = false
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = { Text("") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (totalPages > 0) {
                AnimatedContent(
                    targetState = currentPageIndex,
                    transitionSpec = {
                        val slideDir = if (targetState > initialState) {
                            SlideDirection.Left
                        } else {
                            SlideDirection.Right
                        }
                        (slideIntoContainer(slideDir) + fadeIn())
                            .togetherWith(slideOutOfContainer(slideDir) + fadeOut())
                    },
                    label = "page_transition",
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                ) { pageIndex ->
                    // Per-page zoom state: resets automatically when pageIndex changes
                    var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
                    var offsetX by remember(pageIndex) { mutableFloatStateOf(0f) }
                    var offsetY by remember(pageIndex) { mutableFloatStateOf(0f) }

                    val bitmap = getPageBitmap(pageIndex)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        val newScale = when {
                                            scale <= 1.15f -> 1.33f
                                            scale <= 1.50f -> 1.66f
                                            else -> 1.0f
                                        }
                                        scale = newScale
                                        if (newScale <= 1f) {
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                    },
                                    onTap = { tapOffset ->
                                        if (tapOffset.y < size.height.toFloat() / 3f) {
                                            showTopBar = !showTopBar
                                        } else {
                                            showIndicator = !showIndicator
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startX = down.position.x
                                    val startY = down.position.y

                                    var lastX = startX
                                    var lastY = startY
                                    var isPinching = false
                                    var initialDistance = 0f
                                    var initialScale = scale

                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val changes = event.changes

                                        if (changes.isEmpty()) break

                                        if (changes.size >= 2) {
                                            // --- Pinch-to-zoom ---
                                            if (!isPinching) {
                                                isPinching = true
                                                initialDistance = distanceBetween(
                                                    changes[0].position, changes[1].position
                                                )
                                                initialScale = scale
                                            }

                                            val newDist = distanceBetween(
                                                changes[0].position, changes[1].position
                                            )
                                            val zoomFactor = if (initialDistance > 0f) {
                                                newDist / initialDistance
                                            } else 1f

                                            val newScale = (initialScale * zoomFactor)
                                                .coerceIn(1f, 5f)

                                            scale = newScale

                                            if (newScale <= 1f) {
                                                offsetX = 0f
                                                offsetY = 0f
                                            }
                                            changes.forEach { it.consume() }
                                        } else if (changes.size == 1) {
                                            val change = changes.first()

                                            if (change.pressed) {
                                                lastX = change.position.x
                                                lastY = change.position.y

                                                if (scale > 1f) {
                                                    // --- Pan when zoomed ---
                                                    isPinching = false
                                                    val prevX = change.previousPosition?.x
                                                        ?: change.position.x
                                                    val prevY = change.previousPosition?.y
                                                        ?: change.position.y
                                                    val deltaX = change.position.x - prevX
                                                    val deltaY = change.position.y - prevY

                                                    val maxX = (size.width * (scale - 1)) / 2f
                                                    val maxY = (size.height * (scale - 1)) / 2f
                                                    offsetX = (offsetX + deltaX)
                                                        .coerceIn(-maxX, maxX)
                                                    offsetY = (offsetY + deltaY)
                                                        .coerceIn(-maxY, maxY)
                                                }
                                                change.consume()
                                            } else {
                                                // Finger lifted — only page navigation swipes
                                                if (!isPinching && scale <= 1f) {
                                                    val totalDragX = lastX - startX
                                                    val totalDragY = lastY - startY

                                                    if (
                                                        abs(totalDragX) > abs(totalDragY) &&
                                                        abs(totalDragX) >= 20f
                                                    ) {
                                                        if (totalDragX < -20f) {
                                                            onNextPage()
                                                        } else if (totalDragX > 20f) {
                                                            onPreviousPage()
                                                        }
                                                    }
                                                    // Taps handled by detectTapGestures above
                                                }
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Página ${pageIndex + 1}",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offsetX,
                                        translationY = offsetY
                                    ),
                                contentScale = ContentScale.FillWidth
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surface)
                            )
                        }

                        if (showIndicator) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 32.dp),
                                color = Color.Black.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Página ${currentPageIndex + 1} de $totalPages",
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Euclidean distance between two [Offset] points.
 */
private fun distanceBetween(a: Offset, b: Offset): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return sqrt(dx * dx + dy * dy)
}

private enum class SlideDirection { Left, Right }

private fun slideIntoContainer(
    direction: SlideDirection,
): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(300),
        initialOffsetX = { fullWidth ->
            if (direction == SlideDirection.Left) fullWidth else -fullWidth
        }
    )
}

private fun slideOutOfContainer(
    direction: SlideDirection,
): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(300),
        targetOffsetX = { fullWidth ->
            if (direction == SlideDirection.Left) -fullWidth else fullWidth
        }
    )
}
