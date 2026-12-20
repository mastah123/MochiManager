package com.mochi.manager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import com.mochi.manager.data.MediaCategories
import com.mochi.manager.data.MediaKind
import com.mochi.manager.data.StorageRoots
import com.mochi.manager.ui.browser.CategoryScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.mochi.manager.tabs.FolderTab
import com.mochi.manager.tabs.TabsState
import com.mochi.manager.ui.browser.BrowserScreen
import com.mochi.manager.ui.components.TabPill
import com.mochi.manager.ui.components.TabTopBar
import com.mochi.manager.ui.home.HomeScreen
import com.mochi.manager.ui.theme.LocalMochi
import java.io.File
import kotlinx.coroutines.launch

/**
 * Page 0 is the fixed Home page. Every folder tab is one page to its right,
 * newest first, so swiping right always leads back toward Home.
 */
@Composable
fun MochiApp(
    tabs: TabsState,
    hasAccess: Boolean,
    refreshKey: Int,
    onRequestAccess: () -> Unit,
) {
    val context = LocalContext.current
    val mochi = LocalMochi.current
    val storages = remember(refreshKey) { StorageRoots.detect(context) }
    val counts by produceState(emptyMap<MediaKind, Int>(), refreshKey, hasAccess) {
        value = if (hasAccess) {
            withContext(Dispatchers.IO) {
                MediaKind.entries.associateWith { MediaCategories.count(context, it) }
            }
        } else {
            emptyMap()
        }
    }
    val tabList = tabs.tabs
    val pagerState = rememberPagerState(
        initialPage = tabs.savedPage.coerceIn(0, tabList.size),
        pageCount = { tabList.size + 1 },
    )
    val scope = rememberCoroutineScope()
    var openRequest by remember { mutableIntStateOf(0) }

    // A new tab is added next to Home; once it is composed, slide over to it.
    LaunchedEffect(openRequest) {
        if (openRequest > 0) pagerState.animateScrollToPage(1)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { tabs.saveSelected(it) }
    }

    fun closeTab(id: Long) {
        scope.launch {
            val index = tabList.indexOfFirst { it.id == id }
            if (index >= 0 && index + 1 == pagerState.currentPage) pagerState.scrollToPage(0)
            tabs.close(id)
        }
    }

    // Back goes up one folder; at the tab's top level it closes the tab.
    val currentTab = tabList.getOrNull(pagerState.currentPage - 1)
    BackHandler(enabled = currentTab != null) {
        currentTab?.let { tab ->
            val parent = File(tab.currentPath).parent
            if (tab.currentPath != tab.rootPath && parent != null) {
                tabs.navigate(tab.id, parent)
            } else {
                closeTab(tab.id)
            }
        }
    }

    val pills = buildList {
        add(TabPill(-1L, "Home", Icons.Filled.Home, closable = false))
        tabList.forEach { tab ->
            add(
                TabPill(
                    id = tab.id,
                    label = tabLabel(tab),
                    icon = when {
                        MediaKind.fromRoot(tab.rootPath) != null -> Icons.Filled.Folder
                        tab.currentPath == tab.rootPath -> Icons.Filled.SdCard
                        else -> Icons.Filled.Folder
                    },
                    closable = true,
                ),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(mochi.headerStart)
                .statusBarsPadding(),
        ) {
            TabTopBar(
                pills = pills,
                selectedPage = pagerState.currentPage,
                onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                onClose = { page -> tabList.getOrNull(page - 1)?.let { closeTab(it.id) } },
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            key = { page -> if (page == 0) -1L else tabList.getOrNull(page - 1)?.id ?: (-2L - page) },
        ) { page ->
            if (page == 0) {
                HomeScreen(
                    storages = storages,
                    counts = counts,
                    onOpenStorage = { info ->
                        tabs.open(info.path, info.tabLabel)
                        openRequest++
                    },
                    onOpenCategory = { kind ->
                        tabs.open(kind.rootPath, kind.label)
                        openRequest++
                    },
                )
            } else {
                val tab = tabList.getOrNull(page - 1)
                val kind = tab?.let { MediaKind.fromRoot(it.rootPath) }
                if (tab != null && kind != null) {
                    CategoryScreen(
                        kind = kind,
                        hasAccess = hasAccess,
                        onRequestAccess = onRequestAccess,
                    )
                } else if (tab != null) {
                    BrowserScreen(
                        tab = tab,
                        hasAccess = hasAccess,
                        onRequestAccess = onRequestAccess,
                        onNavigate = { path -> tabs.navigate(tab.id, path) },
                    )
                }
            }
        }
    }
}

private fun tabLabel(tab: FolderTab): String =
    if (tab.currentPath == tab.rootPath) {
        tab.rootLabel
    } else {
        File(tab.currentPath).name.ifEmpty { tab.rootLabel }
    }
