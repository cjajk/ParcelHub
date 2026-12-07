#!/usr/bin/env python3
"""把首页 UI 接入补丁打到 MainScreen.kt 上（幂等，重复执行不会重复插入）。"""
import pathlib
import sys

P = pathlib.Path("app/src/main/java/com/cjajk/parcelhub/ui/screen/MainScreen.kt")
s = P.read_text(encoding="utf-8")

if 'item(key = "unrecognized")' in s:
    print("already patched, nothing to do")
    sys.exit(0)


def rep(old, new, count=1):
    global s
    n = s.count(old)
    if n != count:
        raise SystemExit("anchor mismatch: expected %d got %d -> %s" % (count, n, old[:80]))
    s = s.replace(old, new, count)


# 1) 列表顶部插入"未识别短信"卡片
rep(
    '                            if (list.isEmpty() && queryResult == null) {',
    '                            item(key = "unrecognized") { UnrecognizedCard(vm) }\n'
    '                            if (list.isEmpty() && queryResult == null) {'
)

# 2) 卡片调用传入编辑回调
rep(
    '                                    onSetRemind = { ms -> vm.setRemindAt(item, ms) },\n',
    '                                    onSetRemind = { ms -> vm.setRemindAt(item, ms) },\n'
    '                                    onEdit = { c, st -> vm.updateRecord(item, c, st) },\n'
)

# 3) 粘贴导入按【】分块（原来按空行分，一段多行短信会被拆碎）
rep(
    'raw.split(Regex("\\\\n\\\\s*\\\\n|\\\\n"))',
    'raw.split(Regex("\\\\n\\\\s*\\\\n|(?=\\\\s*【)"))'
)

# 4) PackageCard 签名加 onEdit
rep(
    '    onToggle: () -> Unit,\n    onDelete: () -> Unit,\n    onSetRemind: (Long?) -> Unit,\n    modifier: Modifier = Modifier',
    '    onToggle: () -> Unit,\n    onDelete: () -> Unit,\n    onSetRemind: (Long?) -> Unit,\n    onEdit: (String, String) -> Unit,\n    modifier: Modifier = Modifier'
)

# 5) 编辑弹窗状态
rep(
    '    var showDeleteDialog by remember { mutableStateOf(false) }',
    '    var showDeleteDialog by remember { mutableStateOf(false) }\n    var showEditDialog by remember { mutableStateOf(false) }'
)

# 6) 长按弹窗从"只能删"改成"记录操作"
rep(
    '            title = { Text("删除这条记录？", color = TextPrimary) },',
    '            title = { Text("记录操作", color = TextPrimary) },'
)
rep(
    '            text = { Text("取件码 ${item.code} 将被永久删除", color = TextSecondary) },',
    '            text = { Text("取件码 ${item.code}", color = TextSecondary) },'
)
rep(
    '            dismissButton = {\n'
    '                TextButton(onClick = { showDeleteDialog = false }) { Text("取消", color = TextSecondary) }\n'
    '            }\n'
    '        )\n'
    '    }\n',
    '            dismissButton = {\n'
    '                Row {\n'
    '                    TextButton(onClick = { showDeleteDialog = false; showEditDialog = true }) {\n'
    '                        Text("编辑", color = AccentBlue, fontWeight = FontWeight.Bold)\n'
    '                    }\n'
    '                    TextButton(onClick = { showDeleteDialog = false }) { Text("取消", color = TextSecondary) }\n'
    '                }\n'
    '            }\n'
    '        )\n'
    '    }\n'
    '\n'
    '    if (showEditDialog) {\n'
    '        EditPackageDialog(\n'
    '            code = item.code,\n'
    '            station = item.station,\n'
    '            onDismiss = { showEditDialog = false },\n'
    '            onSave = { newCode, newStation ->\n'
    '                showEditDialog = false\n'
    '                onEdit(newCode, newStation)\n'
    '            }\n'
    '        )\n'
    '    }\n'
)

P.write_text(s, encoding="utf-8")
print("patched ok, %d chars" % len(s))
