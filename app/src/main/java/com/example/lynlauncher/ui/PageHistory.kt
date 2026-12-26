package com.example.lynlauncher.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

/** Saved scroll offsets of one page history step. */
@Immutable
data class ScrollSnapshot(
    val scrolls: Map<String, Int> = emptyMap(),
    val lists: Map<String, Pair<Int, Int>> = emptyMap(),
    val grids: Map<String, Pair<Int, Int>> = emptyMap(),
    val staggered: Map<String, Pair<Int, Int>> = emptyMap(),
)

/** One step in page history: the tab, HOME page, open folder and scroll positions to return to. */
@Immutable
data class PageStep(
    val tabId: String,
    val homePages: Map<String, Int> = emptyMap(),
    val folderId: String? = null,
    val scroll: ScrollSnapshot = ScrollSnapshot(),
)

/**
 * Keeps scroll state per page key, so B restores the scroll of the page it returns to.
 * The same state instance is reused when a page is shown again.
 */
@Stable
class PageScrollMemory {
    private val scrolls = mutableMapOf<String, ScrollState>()
    private val lists = mutableMapOf<String, LazyListState>()
    private val grids = mutableMapOf<String, LazyGridState>()
    private val staggered = mutableMapOf<String, LazyStaggeredGridState>()
    private val pendingScrolls = mutableMapOf<String, Int>()
    private val pendingLists = mutableMapOf<String, Pair<Int, Int>>()
    private val pendingGrids = mutableMapOf<String, Pair<Int, Int>>()
    private val pendingStaggered = mutableMapOf<String, Pair<Int, Int>>()

    fun scroll(key: String): ScrollState = scrolls.getOrPut(key) {
        ScrollState(pendingScrolls.remove(key) ?: 0)
    }

    fun lazyList(key: String): LazyListState = lists.getOrPut(key) {
        val pending = pendingLists.remove(key)
        if (pending != null) {
            LazyListState(pending.first, pending.second)
        } else {
            LazyListState()
        }
    }

    fun lazyGrid(key: String): LazyGridState = grids.getOrPut(key) {
        val pending = pendingGrids.remove(key)
        if (pending != null) {
            LazyGridState(pending.first, pending.second)
        } else {
            LazyGridState()
        }
    }

    fun lazyStaggered(key: String): LazyStaggeredGridState = staggered.getOrPut(key) {
        val pending = pendingStaggered.remove(key)
        if (pending != null) {
            LazyStaggeredGridState(pending.first, pending.second)
        } else {
            LazyStaggeredGridState()
        }
    }

    fun snapshot(): ScrollSnapshot = ScrollSnapshot(
        scrolls = scrolls.mapValues { it.value.value },
        lists = lists.mapValues { it.value.firstVisibleItemIndex to it.value.firstVisibleItemScrollOffset },
        grids = grids.mapValues { it.value.firstVisibleItemIndex to it.value.firstVisibleItemScrollOffset },
        staggered = staggered.mapValues { it.value.firstVisibleItemIndex to it.value.firstVisibleItemScrollOffset },
    )

    suspend fun restore(snapshot: ScrollSnapshot) {
        snapshot.scrolls.forEach { (key, value) ->
            val state = scrolls[key]
            if (state != null) {
                state.scrollTo(value)
            } else {
                pendingScrolls[key] = value
            }
        }
        snapshot.lists.forEach { (key, pos) ->
            val state = lists[key]
            if (state != null) {
                state.scrollToItem(pos.first, pos.second)
            } else {
                pendingLists[key] = pos
            }
        }
        snapshot.grids.forEach { (key, pos) ->
            val state = grids[key]
            if (state != null) {
                state.scrollToItem(pos.first, pos.second)
            } else {
                pendingGrids[key] = pos
            }
        }
        snapshot.staggered.forEach { (key, pos) ->
            val state = staggered[key]
            if (state != null) {
                state.scrollToItem(pos.first, pos.second)
            } else {
                pendingStaggered[key] = pos
            }
        }
    }
}

val LocalPageScroll = staticCompositionLocalOf { PageScrollMemory() }

/** Vertical or horizontal scroll state that is remembered per page key. */
@Composable
fun rememberPageScroll(key: String): ScrollState = LocalPageScroll.current.scroll(key)

/** Lazy list state that is remembered per page key. */
@Composable
fun rememberPageLazyList(key: String): LazyListState = LocalPageScroll.current.lazyList(key)

/** Lazy grid state that is remembered per page key. */
@Composable
fun rememberPageLazyGrid(key: String): LazyGridState = LocalPageScroll.current.lazyGrid(key)

/** Staggered grid state that is remembered per page key. */
@Composable
fun rememberPageLazyStaggeredGrid(key: String): LazyStaggeredGridState =
    LocalPageScroll.current.lazyStaggered(key)
