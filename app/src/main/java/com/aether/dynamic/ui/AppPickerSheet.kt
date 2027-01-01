package com.aether.dynamic.ui

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.util.AppIconCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val icon: Bitmap?,
)

/**
 * 搜尋式 App 選擇器 Bottom Sheet：
 * 可用於管理「喚醒動態島白名單 / 黑名單」與「待機最愛快捷 App（最多 5 個）」。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerSheet(
    title: String,
    subtitle: String,
    selectedPackages: Set<String>,
    maxSelection: Int? = null,
    strings: AppStrings = Strings.of(com.aether.dynamic.island.IslandBus.settings.value.language),
    onSelectionChanged: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val selfPkg = context.packageName
            pm.getInstalledApplications(0)
                .filter { it.packageName != selfPkg }
                .map { info ->
                    val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    val label = runCatching { pm.getApplicationLabel(info).toString() }
                        .getOrDefault(info.packageName)
                    InstalledAppEntry(
                        packageName = info.packageName,
                        label = label,
                        isSystem = isSys,
                        icon = null,
                    )
                }
                .sortedWith(
                    compareBy<InstalledAppEntry> { it.isSystem }
                        .thenBy { it.label.lowercase() }
                )
        }
        loading = false
    }

    val filtered = remember(apps, query, showSystem, selectedPackages) {
        val q = query.trim().lowercase()
        apps.filter { entry ->
            (showSystem || !entry.isSystem || entry.packageName in selectedPackages) &&
                (q.isEmpty() || entry.label.lowercase().contains(q) || entry.packageName.lowercase().contains(q))
        }
    }

    val palette = AetherGlassTheme.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
                }
                if (maxSelection != null) {
                    Text(
                        "${selectedPackages.size}/$maxSelection",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = strings.pickerCloseDesc, tint = palette.textPrimary)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.pickerSearchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = showSystem,
                    onClick = { showSystem = !showSystem },
                    label = { Text(strings.pickerShowSystem) },
                )
                Spacer(Modifier.weight(1f))
                if (maxSelection == null) {
                    TextButton(
                        onClick = {
                            onSelectionChanged(selectedPackages + filtered.map { it.packageName })
                        }
                    ) { Text(strings.pickerSelectAll) }
                }
                TextButton(
                    onClick = { onSelectionChanged(emptySet()) }
                ) { Text(strings.pickerClear) }
            }

            if (loading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    CircularProgressIndicator(color = palette.accent)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                ) {
                    items(filtered, key = { it.packageName }) { entry ->
                        val checked = entry.packageName in selectedPackages
                        val iconBmp = remember(entry.packageName) {
                            AppIconCache.getOrLoad(context, entry.packageName, 72)
                        }
                        val canToggle = checked || maxSelection == null || selectedPackages.size < maxSelection
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) palette.accentSoft else Color.Transparent)
                                .clickable(enabled = canToggle) {
                                    val next = if (checked) selectedPackages - entry.packageName
                                    else selectedPackages + entry.packageName
                                    onSelectionChanged(next)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            if (iconBmp != null && !iconBmp.isRecycled) {
                                Image(
                                    painter = BitmapPainter(iconBmp.asImageBitmap()),
                                    contentDescription = entry.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp)),
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(palette.glassSubtleFill),
                                ) {
                                    Icon(Icons.Filled.Apps, contentDescription = null, tint = palette.textPrimary)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = entry.label,
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = entry.packageName,
                                    color = palette.textTertiary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                enabled = canToggle,
                                onCheckedChange = { isChecked ->
                                    val next = if (isChecked) selectedPackages + entry.packageName
                                    else selectedPackages - entry.packageName
                                    onSelectionChanged(next)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
