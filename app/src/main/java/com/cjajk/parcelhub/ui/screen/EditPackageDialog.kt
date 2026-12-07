package com.cjajk.parcelhub.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 编辑弹窗用到的输入框配色，MainScreen 和 UnrecognizedCard 共用。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun packageFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
)

/**
 * 编辑已有记录：取件码 / 站点 / 承运商。
 * 短信识别错了不用删掉重加，直接改就行。
 */
@Composable
fun EditPackageDialog(
    initialCode: String,
    initialStation: String,
    initialCarrier: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var code by remember { mutableStateOf(initialCode) }
    var station by remember { mutableStateOf(initialStation) }
    var carrier by remember { mutableStateOf(initialCarrier) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑取件信息", fontSize = 16.sp) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("取件码") },
                    singleLine = true,
                    colors = packageFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("站点") },
                    singleLine = false,
                    maxLines = 3,
                    colors = packageFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("快递公司", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("顺丰", "中通", "京东").forEach { name ->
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
                onClick = { onSave(code.trim(), station.trim(), carrier.trim()) },
                enabled = code.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
