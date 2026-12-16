package com.zivlie.smartisanwidgets.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zivlie.smartisanwidgets.InstalledAppInfo
import com.zivlie.smartisanwidgets.WidgetStore
import com.zivlie.smartisanwidgets.WorldClockCity
import com.zivlie.smartisanwidgets.ui.theme.SmBlueBorder
import com.zivlie.smartisanwidgets.ui.theme.SmBlueBottom
import com.zivlie.smartisanwidgets.ui.theme.SmBlueTop
import com.zivlie.smartisanwidgets.ui.theme.SmCardBottom
import com.zivlie.smartisanwidgets.ui.theme.SmCardTop
import com.zivlie.smartisanwidgets.ui.theme.SmGreenBg
import com.zivlie.smartisanwidgets.ui.theme.SmGreenDot
import com.zivlie.smartisanwidgets.ui.theme.SmGreenText
import com.zivlie.smartisanwidgets.ui.theme.SmHairline
import com.zivlie.smartisanwidgets.ui.theme.SmHairlineStrong
import com.zivlie.smartisanwidgets.ui.theme.SmRedBottom
import com.zivlie.smartisanwidgets.ui.theme.SmRedTop
import com.zivlie.smartisanwidgets.ui.theme.SmTextPrimary
import com.zivlie.smartisanwidgets.ui.theme.SmTextSecondary
import com.zivlie.smartisanwidgets.ui.theme.SmWellBottom
import com.zivlie.smartisanwidgets.ui.theme.SmWellTop

@Composable
fun SmartisanCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = shape, ambientColor = Color(0x140F172A), spotColor = Color(0x180F172A))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(SmCardTop, SmCardBottom)))
            .border(1.dp, SmHairline, shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SmartisanWell(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(SmWellTop, SmWellBottom)))
            .border(1.dp, SmHairline, shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SmartisanPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(SmBlueTop, SmBlueBottom))
                else Brush.verticalGradient(listOf(Color(0xFFB5C4DC), Color(0xFFA2B3CE))),
            )
            .border(1.dp, if (enabled) SmBlueBorder else Color(0xFF93A5C2), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun SmartisanSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF2F6))))
            .border(1.dp, SmHairlineStrong, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SmTextPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = SmTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun SmartisanRedPill(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(SmRedTop, SmRedBottom)))
            .border(1.dp, Color(0xFFB8281B), shape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun SmartisanStatusPill(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(SmGreenBg)
            .border(1.dp, Color(0x3810B981), shape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(SmGreenDot),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            color = SmGreenText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun WidgetSourceDialog(
    title: String,
    initialUrl: String,
    initialLabel: String,
    initialRefreshMinutes: Int,
    initialHotspotsEnabled: Boolean = true,
    showHotspotsOption: Boolean = true,
    onDismiss: () -> Unit,
    onSaveUrl: (url: String, label: String, refreshMinutes: Int, enableHotspots: Boolean) -> Unit,
    onPickLocalHtml: (refreshMinutes: Int) -> Unit,
) {
    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel) }
    var refreshMinutes by remember(initialRefreshMinutes) { mutableIntStateOf(initialRefreshMinutes) }
    var hotspotsEnabled by remember(initialHotspotsEnabled) { mutableStateOf(initialHotspotsEnabled) }
    var hotspotsTouchedByUser by remember(initialUrl) { mutableStateOf(false) }

    val refreshOptions = listOf(15 to "15 分钟", 30 to "30 分钟", 60 to "60 分钟", 0 to "仅手动")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDFEFF),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                color = SmTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("卡片名称", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmBlueTop,
                        unfocusedBorderColor = SmHairlineStrong,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                    ),
                )

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { newUrl ->
                        urlText = newUrl
                        if (!hotspotsTouchedByUser) {
                            hotspotsEnabled = WidgetStore.inferDefaultHotspots(newUrl, null)
                        }
                    },
                    label = { Text("HTML 网址 (GitHub Pages / HTTPS)", fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmBlueTop,
                        unfocusedBorderColor = SmHairlineStrong,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                    ),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "后台自动刷新间隔",
                        color = SmTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        refreshOptions.forEach { (mins, name) ->
                            val selected = refreshMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) SmBlueBottom else Color(0xFFF1F4F8),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SmBlueBorder else SmHairline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { refreshMinutes = mins },
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = name,
                                        color = if (selected) Color.White else SmTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showHotspotsOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF3F5F9))
                            .border(1.dp, SmHairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "日历 / 天气桌面直达热区",
                                color = SmTextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "清单、打卡、时钟建议关闭，整卡打开交互页",
                                color = SmTextSecondary,
                                fontSize = 10.5.sp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = hotspotsEnabled,
                            onCheckedChange = {
                                hotspotsTouchedByUser = true
                                hotspotsEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SmBlueBottom,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFD0D5DF),
                            ),
                        )
                    }
                }

                SmartisanSecondaryButton(
                    text = "导入手机本地 .html 文件（离线运行）",
                    icon = Icons.Rounded.FolderOpen,
                    onClick = { onPickLocalHtml(refreshMinutes) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            SmartisanPrimaryButton(
                text = "保存并应用",
                onClick = { onSaveUrl(urlText, labelText, refreshMinutes, hotspotsEnabled) },
            )
        },
        dismissButton = {
            SmartisanSecondaryButton(
                text = "取消",
                onClick = onDismiss,
            )
        },
    )
}

@Composable
fun WorldClockCityDialog(
    initialZones: List<String>,
    cities: List<WorldClockCity>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var selectedSlot by remember { mutableIntStateOf(0) }
    var zones by remember(initialZones) {
        mutableStateOf(
            if (initialZones.size == 3) initialZones else WidgetStore.DEFAULT_WORLD_CLOCK_ZONES,
        )
    }
    val slotTitles = listOf("第 1 行", "第 2 行", "第 3 行")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDFEFF),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "配置原生世界时钟城市",
                color = SmTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    slotTitles.forEachIndexed { index, title ->
                        val active = selectedSlot == index
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) SmBlueBottom else Color(0xFFF1F4F8),
                            border = BorderStroke(1.dp, if (active) SmBlueBorder else SmHairline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedSlot = index },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) Color(0xFFE3ECFF) else SmTextSecondary,
                                    fontSize = 10.sp,
                                )
                                Text(
                                    text = WidgetStore.cityNameForZone(zones[index]),
                                    color = if (active) Color.White else SmTextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, SmHairline, RoundedCornerShape(12.dp)),
                ) {
                    items(cities, key = { it.zoneId }) { city ->
                        val isSelected = zones[selectedSlot] == city.zoneId
                        AppPickerRow(
                            label = city.name,
                            subLabel = city.zoneId,
                            selected = isSelected,
                            onClick = {
                                zones = zones.toMutableList().also { it[selectedSlot] = city.zoneId }
                            },
                        )
                        HorizontalDivider(thickness = 1.dp, color = SmHairline)
                    }
                }
            }
        },
        confirmButton = {
            SmartisanPrimaryButton(
                text = "保存并同步桌面",
                onClick = { onSave(zones) },
            )
        },
        dismissButton = {
            SmartisanSecondaryButton(
                text = "取消",
                onClick = onDismiss,
            )
        },
    )
}

@Composable
fun AppPickerDialog(
    title: String,
    autoOptionLabel: String,
    currentPackage: String,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSelect: (packageName: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDFEFF),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                color = SmTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索应用名称或包名…", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmBlueTop,
                        unfocusedBorderColor = SmHairlineStrong,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                    ),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, SmHairline, RoundedCornerShape(12.dp)),
                ) {
                    item(key = "__auto__") {
                        AppPickerRow(
                            label = autoOptionLabel,
                            subLabel = "优先匹配 Google / 系统默认应用",
                            selected = currentPackage.isBlank(),
                            onClick = { onSelect("") },
                        )
                        HorizontalDivider(thickness = 1.dp, color = SmHairline)
                    }

                    items(filtered, key = { it.packageName }) { app ->
                        AppPickerRow(
                            label = app.label,
                            subLabel = app.packageName,
                            selected = currentPackage == app.packageName,
                            onClick = { onSelect(app.packageName) },
                        )
                        HorizontalDivider(thickness = 1.dp, color = SmHairline)
                    }
                }
            }
        },
        confirmButton = {
            SmartisanSecondaryButton(
                text = "关闭",
                onClick = onDismiss,
            )
        },
    )
}

@Composable
private fun AppPickerRow(
    label: String,
    subLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) Color(0xFFEDF3FF) else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (selected) SmBlueBottom else SmTextPrimary,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subLabel,
                color = SmTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = SmBlueBottom,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
