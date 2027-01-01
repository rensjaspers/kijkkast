package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

@Composable
fun FollowSelection(list: LazyListState, target: Int) {
    val first = target.coerceAtLeast(0)
    FollowTarget(first, { list.scrollToItem(first) }, { list.animateScrollToItem(first) })
}

@Composable
fun FollowSelection(grid: LazyGridState, target: Int) {
    FollowTarget(target, { grid.scrollToItem(target) }, { grid.animateScrollToItem(target) })
}

@Composable
private fun FollowTarget(target: Int, snap: suspend () -> Unit, animate: suspend () -> Unit) {
    val pace = remember { SelectionPace() }
    LaunchedEffect(target) {
        if (pace.isRapid()) {
            snap()
        } else {
            animate()
        }
    }
}
