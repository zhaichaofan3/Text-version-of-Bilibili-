package com.example.bilitext

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val MAX_RECOMMENDATION_UPS = 20

@Composable
internal fun RecommendationSelectionScreen(
    selected: List<FollowedUp>,
    ups: List<FollowedUp>,
    isLoading: Boolean,
    errorText: String,
    hasMore: Boolean,
    onBack: () -> Unit,
    onSave: (List<FollowedUp>) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var draft by remember(selected) { mutableStateOf(selected) }
    var query by remember { mutableStateOf("") }
    val selectedIds = draft.map { it.mid }.toSet()
    val filtered = if (query.isBlank()) ups else ups.filter { it.name.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(tr("选择 UP 主"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(tr("已选 %d/%d", draft.size, MAX_RECOMMENDATION_UPS), color = Signal, style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { onSave(draft) }) { Text(tr("保存"), color = Signal) }
        }
        HorizontalDivider(color = Line)
        Text(tr("首页“指定 UP”推荐只会展示这里选中的 UP 主视频。可以多选，最多 %d 个。", MAX_RECOMMENDATION_UPS),
            color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            singleLine = true,
            placeholder = { Text(tr("在已加载的关注中筛选"), color = Dim) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Default.Close, contentDescription = tr("清除筛选"), tint = Muted)
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Signal,
                unfocusedBorderColor = Line,
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                cursorColor = Signal
            ),
            shape = RoundedCornerShape(8.dp)
        )
        Spacer(Modifier.height(8.dp))
        when {
            isLoading && ups.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载关注列表…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                if (ups.isEmpty() && errorText.isBlank()) item {
                    Text(tr("还没有关注任何 UP 主"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp))
                }
                if (filtered.isEmpty() && query.isNotBlank()) item {
                    Text(tr("已加载的关注中没有匹配的 UP 主，可先加载更多"), color = Muted,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                }
                items(filtered, key = { it.mid }) { up ->
                    val checked = up.mid in selectedIds
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { next ->
                                if (next) {
                                    if (draft.size >= MAX_RECOMMENDATION_UPS) {
                                        Toast.makeText(context, tr("最多选择 %d 个 UP 主", MAX_RECOMMENDATION_UPS), Toast.LENGTH_SHORT).show()
                                    } else {
                                        draft = draft + up
                                    }
                                } else {
                                    draft = draft.filterNot { it.mid == up.mid }
                                }
                            })
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Spacer(Modifier.width(10.dp))
                        UpAvatar(up.face, Modifier.size(40.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(up.name, color = Ink, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(up.sign.ifBlank { tr("UID %d", up.mid) }, color = Muted,
                                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
