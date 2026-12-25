package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal data class FollowedUp(
    val mid: Long,
    val name: String,
    val face: String = "",
    val sign: String = "",
    val official: Boolean = false
)

internal data class FollowingPage(val items: List<FollowedUp>, val hasMore: Boolean)

@Composable
internal fun FollowingScreen(
    items: List<FollowedUp>,
    isLoading: Boolean,
    errorText: String,
    hasMore: Boolean,
    onBack: () -> Unit,
    onOpenUp: (FollowedUp) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    pins: List<FollowedUp> = emptyList(),
    onTogglePin: (FollowedUp) -> Unit = {},
    onSearchUps: suspend (String, Int) -> FollowingPage = { _, _ -> FollowingPage(emptyList(), false) }
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    var searchUps by remember { mutableStateOf(emptyList<FollowedUp>()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    var searchPage by remember { mutableStateOf(1) }
    var searchHasMore by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val listState = rememberLazyListState()

    fun runSearch(keyword: String, page: Int = 1) {
        val clean = keyword.trim()
        searchJob?.cancel()
        submittedQuery = clean
        searchError = ""
        if (page == 1) scope.launch { listState.scrollToItem(0) }
        if (clean.isEmpty()) {
            searchUps = emptyList()
            searchLoading = false
            searchPage = 1
            searchHasMore = false
            return
        }
        if (page > 1 && (searchLoading || !searchHasMore)) return
        searchLoading = true
        if (page == 1) searchUps = emptyList()
        searchJob = scope.launch {
            try {
                val result = onSearchUps(clean, page)
                if (submittedQuery == clean) {
                    searchUps = if (page == 1) result.items else (searchUps + result.items).distinctBy { up -> up.mid }
                    searchPage = page
                    searchHasMore = result.hasMore
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (submittedQuery == clean) searchError = failure.message ?: tr("搜索失败，请重试")
            }
            searchLoading = false
        }
    }

    val searching = submittedQuery.isNotBlank()
    val pinnedIds = remember(pins) { pins.mapTo(mutableSetOf()) { it.mid } }
    val displayed = remember(pins, items, searchUps, submittedQuery) {
        if (searching) arrangeFollowedUps(pins, searchUps, submittedQuery)
        else arrangeFollowedUps(pins, items)
    }
    val headerLoading = if (searching) searchLoading && searchUps.isNotEmpty() else isLoading && items.isNotEmpty()
    val handleTogglePin: (FollowedUp) -> Unit = { up ->
        val wasPinned = up.mid in pinnedIds
        onTogglePin(up)
        if (!wasPinned) scope.launch { listState.scrollToItem(0) }
    }

    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(tr("我的关注"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (headerLoading) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Signal, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
        }
        HorizontalDivider(color = Line)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { value ->
                    query = value
                    if (value.isBlank() && submittedQuery.isNotBlank()) runSearch("")
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(tr("搜索 UP 主"), color = Dim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = ""; runSearch("") }) {
                            Icon(Icons.Default.Close, contentDescription = tr("清空"), tint = Muted)
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); runSearch(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Signal,
                    unfocusedBorderColor = Line,
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    cursorColor = Signal
                ),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { focusManager.clearFocus(); runSearch(query) }) {
                Icon(Icons.Default.Search, contentDescription = tr("搜索"), tint = Signal)
            }
        }
        if (searching) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("搜索结果"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(tr("“%s”", submittedQuery), color = Dim, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (searching) {
            when {
                searchLoading && searchUps.isEmpty() && displayed.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(tr("正在搜索…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                    if (searchError.isNotBlank()) item { RetryMessage(searchError) { runSearch(submittedQuery) } }
                    if (displayed.isEmpty() && searchError.isBlank() && !searchLoading) item {
                        Text(tr("没有找到匹配的 UP 主"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp))
                    }
                    itemsIndexed(displayed, key = { _, up -> up.mid }) { _, up ->
                        FollowedUpRow(up, up.mid in pinnedIds, handleTogglePin, onOpenUp)
                    }
                    if (searchHasMore) item { LoadMoreButton(searchLoading) { runSearch(submittedQuery, searchPage + 1) } }
                    item { Spacer(Modifier.height(18.dp)) }
                }
            }
        } else {
            when {
                isLoading && displayed.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(tr("正在加载关注列表…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), state = listState) {
                    if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                    if (displayed.isEmpty() && errorText.isBlank()) item {
                        Text(tr("还没有关注任何 UP 主"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp))
                    }
                    itemsIndexed(displayed, key = { _, up -> up.mid }) { _, up ->
                        FollowedUpRow(up, up.mid in pinnedIds, handleTogglePin, onOpenUp)
                    }
                    if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                    item { Spacer(Modifier.height(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FollowedUpRow(
    up: FollowedUp,
    pinned: Boolean,
    onTogglePin: (FollowedUp) -> Unit,
    onOpenUp: (FollowedUp) -> Unit
) {
    Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)
            .clickable { onOpenUp(up) }) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            UpAvatar(up.face, Modifier.size(46.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(up.name, color = Ink, style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (pinned) {
                        Spacer(Modifier.width(6.dp))
                        Text(tr("置顶"), color = Signal, style = MaterialTheme.typography.labelMedium)
                    }
                    if (up.official) {
                        Spacer(Modifier.width(6.dp))
                        Text(tr("认证"), color = Signal, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(up.sign, color = Muted, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(tr("UID %d", up.mid), color = Dim, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = { onTogglePin(up) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.PushPin, contentDescription = tr(if (pinned) "取消置顶" else "置顶"),
                    tint = if (pinned) Signal else Muted, modifier = Modifier.size(20.dp))
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                tint = Dim, modifier = Modifier.size(18.dp))
        }
    }
}
