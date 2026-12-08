package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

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
    onRetry: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(tr("我的关注"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (isLoading && items.isNotEmpty()) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Signal, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
        }
        HorizontalDivider(color = Line)
        when {
            isLoading && items.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载关注列表…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                if (items.isEmpty() && errorText.isBlank()) item {
                    Text(tr("还没有关注任何 UP 主"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp))
                }
                itemsIndexed(items, key = { _, up -> up.mid }) { _, up ->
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
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                                tint = Dim, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
