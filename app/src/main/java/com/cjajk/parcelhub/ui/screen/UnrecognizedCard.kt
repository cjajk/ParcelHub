package com.cjajk.parcelhub.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cjajk.parcelhub.data.UnrecognizedSms
import com.cjajk.parcelhub.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 首页顶部的"没认出来的短信"卡片。
 * 短信收到了但解析失败时不再静默丢掉，用户可以点一下直接补录。
 */
@Composable
fun UnrecognizedCard(vm: MainViewModel) {
    val list by vm.unrecognized.collectAsState()
    if (list.isEmpty()) return

    var expanded by remember { mutableStateOf(false) }
    var recoverTarget by remember { mutableStateOf<UnrecognizedSms?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "有 ${list.size} 条短信没认出来",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "收起" else "去看看")
                }
            }
            if (!expanded) {
                Text(
                    "可能是新型取件短信，点"去看看"手动补录一条",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f)
                )
            } else {
                list.forEach { item ->
                    UnrecognizedRow(
                        item = item,
                        onRecover = { recoverTarget = item },
                        onDismiss = { vm.dismissUnrecognized(item) }
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { vm.clearUnrecognized() }) {
                        Text("全部忽略", fontSize = 12.sp)
                    }
                }
            }
        }
    }

    recoverTarget?.let { target ->
        RecoverDialog(
            item = target,
            onDismiss = { recoverTarget = null },
            onConfirm = { code, station, carrier ->
                vm.recoverUnrecognized(target, code, station, carrier)
                recoverTarget = null
            }
        )
    }
}

@Composable
private fun UnrecognizedRow(
    item: UnrecognizedSms,
    onRecover: () -> Unit,
    onDismiss: () -> Unit
) {
    val time = remember(item.time) {
        SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(item.time))
    }
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(
            "${item.sender.ifBlank { "未知号码" }} · $time · ${item.reason}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(4.dp))
        Text(item.body, fontSize = 12.sp, maxLines = 3)
        Spacer(Modifier.height(4.dp))
        Row {
            TextButton(onClick = onRecover) { Text("补录", fontSize = 12.sp) }
            TextButton(onClick = onDismiss) { Text("忽略", fontSize = 12.sp) }
        }
    }
}

@Composable
private fun RecoverDialog(
    item: UnrecognizedSms,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var station by remember { mutableStateOf("") }
    var carrier by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("从短信补录", fontSize = 16.sp) },
        text = {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(8.dp)
                ) {
                    Text(item.body, fontSize = 11.sp, maxLines = 4)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("取件码") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("站点（可不填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COUR_KEYS.forEach { name ->
                        FilterChip(
                            selected = carrier == name,
                            onClick = { carrier = if (carrier == name) "" else name },
                            label = { Text(name, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code.trim(), station.trim(), carrier.trim()) },
                enabled = code.isNotBlank()
            ) { Text("添加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private val COUR_KEYS = listOf("顺丰", "中通", "圆通", "韵达", "申通", "极兔", "京东", "EMS")
