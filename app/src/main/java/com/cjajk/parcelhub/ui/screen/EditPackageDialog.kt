package com.cjajk.parcelhub.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 弹窗输入框配色（与首页深色主题一致，独立定义避免依赖 MainScreen 的 private 函数） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun packageFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGray,
    focusedLabelColor = AccentBlue,
    unfocusedLabelColor = TextSecondary,
    cursorColor = AccentBlue
)

/**
 * 编辑已有记录：取件码 / 驿站可以改，识别错了不用删掉重加。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPackageDialog(
    code: String,
    station: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var editCode by remember { mutableStateOf(code) }
    var editStation by remember { mutableStateOf(station) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = { Text("编辑这条记录", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("识别错了可以在这里直接改", fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = editCode,
                    onValueChange = { editCode = it },
                    label = { Text("取件码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = packageFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = editStation,
                    onValueChange = { editStation = it },
                    label = { Text("驿站 / 柜机") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = packageFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = editCode.isNotBlank(),
                onClick = { onSave(editCode.trim(), editStation.trim()) }
            ) {
                Text("保存", color = AccentBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = TextSecondary) }
        }
    )
}
