package com.cjajk.parcelhub.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cjajk.parcelhub.data.UnrecognizedSms
import com.cjajk.parcelhub.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 首页的"没认出来的短信"入口。
 * 收到快递短信但解析失败时不再静默丢弃，这里给出补录通道。
 */
@Composable
fun UnrecognizedCard(vm: MainViewModel) {
    val items by vm.unrecognized.collectAsState()
    if (items.isEmpty()) return

    var expanded by remember { mutableStateOf(false) }
    var recoverTarget by remember { mutableStateOf<UnrecognizedSms?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "有 ${items.size} 条短信没认出来",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarnOrange
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "可能是新的短信格式，点一下可以手动补录",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "收起" else "查看", color = AccentBlue, fontWeight = FontWeight.Bold)
                }
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${item.sender.ifBlank { "未知号码" }} · ${formatUnrecognizedTime(item.time)}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                item.body,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WarnOrange.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(item.reason.ifBlank { "未识别" }, fontSize = 10.sp, color = WarnOrange)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { recoverTarget = item }) {
                            Text("补录", color = AccentBlue, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { vm.dismissUnrecognized(item) }) {
                            Text("忽略", color = TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { vm.clearUnrecognized() }) {
                        Text("全部忽略", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    val target = recoverTarget
    if (target != null) {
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
private fun RecoverDialog(
    item: UnrecognizedSms,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    var station by remember { mutableStateOf("") }
    var carrier by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text("手动补录", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    item.body,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("取件码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = packageFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("驿站/柜机（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = packageFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = carrier,
                    onValueChange = { carrier = it },
                    label = { Text("快递公司（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = packageFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (code.isBlank()) {
                        Toast.makeText(context, "取件码不能为空", Toast.LENGTH_SHORT).show()
                    } else {
                        onConfirm(code, station, carrier)
                    }
                }
            ) {
                Text("保存", color = AccentBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
        }
    )
}

private fun formatUnrecognizedTime(ts: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ts))
