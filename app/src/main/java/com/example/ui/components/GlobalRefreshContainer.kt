package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

/**
 * Reusable app-wide refresh container supporting BOTH:
 *  - Pull-down to refresh from the top (via Material 3 PullToRefreshBox)
 *  - Pull-up overscroll to refresh from the bottom (via NestedScrollConnection)
 *
 * Works across all tabs, all Daily Program bands, Quran, Adhkar, Tasbih, Sohba, Profile,
 * Qibla, QuizPlay, and Admin screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalRefreshContainer(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pullUpToRefreshConnection = remember(isRefreshing) {
        var bottomOverscroll = 0f
        var triggered = false
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && !isRefreshing) {
                    bottomOverscroll += -available.y
                    if (bottomOverscroll >= 120f && !triggered) {
                        triggered = true
                        bottomOverscroll = 0f
                        onRefresh()
                    }
                } else if (available.y >= 0f) {
                    bottomOverscroll = 0f
                    triggered = false
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                bottomOverscroll = 0f
                triggered = false
                return Velocity.Zero
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullUpToRefreshConnection)
    ) {
        Box(modifier = Modifier.fillMaxSize(), content = content)
    }
}

/**
 * Consistent 48.dp+ reload button for headers/top bars across the entire app.
 */
@Composable
fun GlobalRefreshIconButton(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "global_refresh_button"
) {
    IconButton(
        onClick = { if (!isRefreshing) onRefresh() },
        modifier = modifier.testTag(testTag)
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "تحديث التطبيق والمحتوى"
            )
        }
    }
}
