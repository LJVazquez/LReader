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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs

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
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startX = down.position.x
                                var lastX = startX
                                var consumed = false

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) break
                                    lastX = change.position.x
                                    change.consume()
                                    consumed = true
                                }

                                if (!consumed) return@awaitEachGesture

                                val totalDrag = lastX - startX
                                if (abs(totalDrag) < 20f) {
                                    val height = size.height.toFloat()
                                    if (down.position.y < height / 3f) {
                                        showTopBar = !showTopBar
                                    } else {
                                        showIndicator = !showIndicator
                                    }
                                } else if (totalDrag < 0f) {
                                    onNextPage()
                                } else {
                                    onPreviousPage()
                                }
                            }
                        }
                ) { pageIndex ->
                    val bitmap = getPageBitmap(pageIndex)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Página ${pageIndex + 1}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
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
