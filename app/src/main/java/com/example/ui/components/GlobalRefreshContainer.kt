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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Reusable app-wide refresh container supporting standard pull-down from the top
 * (via Material 3 PullToRefreshBox). Bottom overscroll auto-refresh is intentionally
 * disabled so scrolling to the end of lists never triggers unexpected reloads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalRefreshContainer(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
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
