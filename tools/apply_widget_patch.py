#!/usr/bin/env python3
"""给 DeepLinks / AndroidManifest / widget_quick_entry 打一次性补丁（幂等）。"""
import pathlib

ROOT = pathlib.Path(".")
DL = ROOT / "app/src/main/java/com/cjajk/parcelhub/util/DeepLinks.kt"
MF = ROOT / "app/src/main/AndroidManifest.xml"
QL = ROOT / "app/src/main/res/layout/widget_quick_entry.xml"


def patch(path, old, new, marker, count=1):
    s = path.read_text(encoding="utf-8")
    if marker in s:
        print("%s already patched" % path.name)
        return
    n = s.count(old)
    if n != count:
        raise SystemExit("anchor mismatch in %s: expected %d got %d" % (path.name, count, n))
    path.write_text(s.replace(old, new, count), encoding="utf-8")
    print("%s patched" % path.name)


ID_CODE = '''    /**
     * 一键打开「取件身份码」：菜鸟裹裹 → 淘宝 → 拼多多，谁装了走谁。
     * 驿站扫身份码取件，不需要在 App 里一层层点。
     */
    fun openIdCode(context: Context) {
        if (tryOpen(context, "cainiao://desktop/station_code", "com.cainiao.wireless")) return
        if (tryOpen(context, "cainiao://", "com.cainiao.wireless")) return
        if (tryOpenIdentityOnTaobao(context)) return
        if (tryOpenIdentityOnPdd(context)) return
        Toast.makeText(context, "未安装菜鸟/淘宝/拼多多，无法打开身份码", Toast.LENGTH_LONG).show()
    }

    private fun tryOpenIdentityOnTaobao(context: Context): Boolean {
        val pkg = "com.taobao.taobao"
        val h5 = "https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code?x-ssr=true"
        if (tryOpen(context, "taobao://m.taobao.com/tbopen/index.html?h5Url=${Uri.encode(h5)}", pkg)) return true
        return tryOpen(context, h5, pkg)
    }

    private fun tryOpenIdentityOnPdd(context: Context): Boolean {
        val pkg = "com.xunmeng.pinduoduo"
        val uri = "pinduoduo://com.xunmeng.pinduoduo/mdkd/package?tab=ID_CODE&entry_source=11"
        return tryOpen(context, uri, pkg)
    }

'''

patch(DL, "    /** 淘宝身份码 */", ID_CODE + "    /** 淘宝身份码 */", marker="fun openIdCode(")

MANIFEST_BLOCK = '''
        <receiver
            android:name=".widget.IdCodeWidgetProvider"
            android:exported="true">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_idcode_info" />
        </receiver>

        <activity
            android:name=".widget.WidgetJumpActivity"
            android:exported="false"
            android:theme="@android:style/Theme.Translucent.NoTitleBar"
            android:excludeFromRecents="true"
            android:noHistory="true" />
'''

patch(MF, "\n    </application>", MANIFEST_BLOCK + "\n    </application>", marker="IdCodeWidgetProvider")

QL_OLD_OPEN = '''<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="horizontal"
    android:background="@drawable/widget_root_bg"
    android:padding="10dp"
    android:gravity="center"
    android:weightSum="5">'''

QL_NEW_OPEN = '''<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_root_bg"
    android:clipToOutline="true"
    android:outlineProvider="background">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="horizontal"
        android:padding="10dp"
        android:gravity="center"
        android:weightSum="5">'''

s = QL.read_text(encoding="utf-8")
if "clipToOutline" in s:
    print("widget_quick_entry.xml already patched")
else:
    if s.count(QL_OLD_OPEN) != 1:
        raise SystemExit("widget_quick_entry root anchor mismatch")
    s = s.replace(QL_OLD_OPEN, QL_NEW_OPEN, 1)
    tail = "</LinearLayout>"
    idx = s.rfind(tail)
    s = s[: idx + len(tail)] + "\n</FrameLayout>\n" + s[idx + len(tail):].lstrip("\n")
    QL.write_text(s, encoding="utf-8")
    print("widget_quick_entry.xml patched")

print("done")
