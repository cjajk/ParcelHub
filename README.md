# ParcelHub 快递聚合

> 把散落在短信里的取件码，收进一个 App。

![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/version-1.0.0-blue)
![License](https://img.shields.io/badge/license-MIT-green)

**ParcelHub 是一个 Android 本地工具，专门解决“取件码散在各家短信里”这件事。**

网购多了之后，取件码会同时出现在淘宝、拼多多、菜鸟、丰巢、驿站群发的短信里，真到楼下才发现翻不到那条短信。ParcelHub 在短信到达的瞬间完成解析、落库、提醒，取件时直接复制码，或者一键拉起对应 App 的身份码，不用在几个 App 之间来回跳。

它不查“包裹在路上走到哪了”，只关心“现在能不能取、码是多少”。

## 截图与演示

| 待取列表 | 快捷取件 | 快递查询 |
| :--: | :--: | :--: |
| ![待取列表](docs/screenshots/main.png) | ![快捷取件](docs/screenshots/quick.png) | ![快递查询](docs/screenshots/express.png) |

完整操作演示（短信导入 → 解析 → 复制取件码 → 拉起身份码）：

![演示](docs/screenshots/demo.gif)

## 项目目标

| 要做 | 不做 |
| --- | --- |
| 短信自动解析取件码，零手动录入 | 不做账号体系，不强制登录 |
| 数据全部留在本机，不外传 | 不上传短信内容到服务器 |
| 一屏看到所有待取包裹，一键复制/拉起 | 不做电商比价、不做社区 |
| 到点提醒，重启后闹钟不丢 | 不做后台常驻、不偷跑电量 |

当前版本 **v1.0.0（versionCode 2）**，最低 Android 8.0（API 26），targetSdk 35。

## 功能

**取件码管理**

- 短信自动解析：提取取件码、驿站名、快递公司、手机尾号，落库时自动去重
- 首次启动回扫：安装后自动扫描最近 7 天短信，不用等下一条
- 手动添加 / 剪贴板批量导入：粘贴多条短信一次性解析
- 待取 / 已取双栏：点卡片复制取件码，标记已取后自动置灰划线，支持长按删除与撤销
- 未识别短信兜底：解析失败的短信不会静默丢弃，进“待确认”区，可手动补录

**快捷取件**

- 身份码组：一键拉起淘宝 / 拼多多 / 菜鸟 / 顺丰 / 京东的取件身份码
- 待取列表组：直接跳到各平台的待取包裹页
- 顺丰未安装时自动降级到微信小程序

**快递查询**

- 输入单号查物流轨迹，自动识别快递公司，失败可手动指定
- 查询结果可编辑取件码、驿站名后保存到本地列表
- 快递100 密钥在 App 内自行配置，不写进仓库

**提醒与桌面**

- 单个包裹独立设置提醒时间；右上角闹钟可设每日统一提醒
- 手机重启后自动恢复全部闹钟
- 桌面小组件显示待取数量，点一下直接复制取件码

**UI**

- 深色玻璃拟态，纯黑背景，底部栏 Haze 毛玻璃（Android 12+ 真模糊，低版本降级半透明）
- 侧边栏转置键可长按拖拽调整位置，位置持久记忆

## 架构

单 Activity + 单 ViewModel + 一个数据仓库。数据只有一份，不为了分层而分层。

```
   SMS 广播 ─┐
 剪贴板导入 ─┼─► SmsParser ──解析失败──► UnrecognizedStore ──► 待确认卡片（人工补录）
  手动添加 ─┘        │
                     │ 解析成功
                     ▼
              PackageStore（SharedPreferences + JSON
                            内存缓存 / 同步锁 / 去重窗口）
                     │
                     ▼
              MainViewModel（StateFlow 单一数据源）
                     │
        ┌────────────┴─────────────┐
        ▼                          ▼
  Compose UI 页面            ReminderScheduler（AlarmManager）
        │                          │
        │                          ▼
        │                    ReminderReceiver ──► 通知
        │                          ▲
        │                    BootReceiver（开机恢复）
        ▼
  AppWidgetProvider（RemoteViews 小组件）
```

技术选型：Kotlin + Jetpack Compose + Material 3，MVVM 手写 ViewModel（不引 DI 框架），SharedPreferences + JSON 持久化，OkHttp 调快递100 接口。

## 模块拆分

| 模块 | 关键文件 | 职责 |
| --- | --- | --- |
| 短信解析 | `data/SmsParser.kt`、`service/SmsReceiver.kt` | 归一化文本 → 判定是否快递短信 → 三级策略抽取取件码 → 识别快递公司/驿站/尾号；失败时返回失败原因 |
| 本地存储 | `data/PackageStore.kt`、`data/PackageRecord.kt`、`data/UnrecognizedStore.kt` | 单一 JSON 落库，带内存缓存与同步锁；批量写入只刷一次磁盘；负责去重、编辑、标记已取、提醒时间；未识别短信单独存放 |
| UI | `ui/screen/MainScreen.kt`、`ui/screen/EditPackageDialog.kt`、`ui/screen/UnrecognizedCard.kt`、`ui/theme/` | 三个 Tab 的主界面、编辑弹窗、未识别卡片；状态来自 ViewModel，单向数据流 |
| 数据同步 | `ui/viewmodel/MainViewModel.kt`、`util/ExpressQuery.kt`、`util/ExpressKeyStore.kt` | 订阅 Store 变化并向外暴露 StateFlow；对接快递100 查询物流；密钥用 DataStore 持久化，查询结果回写本地 |
| 提醒 | `reminder/ReminderScheduler.kt`、`reminder/ReminderReceiver.kt`、`reminder/BootReceiver.kt` | AlarmManager 精确闹钟调度、到点发通知、开机后重建全部闹钟 |
| 快捷拉起 | `util/DeepLinks.kt` | 各平台身份码 / 待取列表的 deeplink 与未安装时的降级路径 |
| 桌面小组件 | `widget/*` | 待取数量小组件、身份码小组件、点击复制与跳转 |
| 构建 | `.github/workflows/build-apk.yml` | push main 触发：单元测试 → assembleDebug → 上传 APK 产物 |

## 几个实现上的取舍

**取件码三级兜底。** 强关键词（“取件码/取货码/出库码”）命中就直接取后面的串；弱关键词（“凭/出示”）必须再过一遍形态校验才敢用；都没有就走三段码兜底正则。三级依次降级，比单条正则更抗短信模板变化。

**“像码”的校验比正则本身更重要。** 手机号、日期、超过 12 位的纯数字、带 `/ . @ http` 的串一律不算取件码。营销短信里到处是数字，不过滤就全是脏数据。

**快递公司识别有优先级。** 先看 `【】` 短信签名（最准），再匹配英文缩写并加词边界（否则 `items` 里的 `ems` 会误命中 EMS），最后才全文扫中文关键词；关键词按长度降序匹配，避免“菜鸟”抢了“菜鸟驿站”。

**驿站名宁可留空，也不截半句垃圾。** 先用“已存放至 XX”“到 XX 取”这类句式整句取，再退回关键词回扫（前 10 字 + 关键词 + 后 8 字），一路带停字表（到/已/请/凭/取件…）。取不到就空着，允许用户手动改，比塞一句残缺文本好。

**去重不按“码 + 站点”。** 站点是解析出来的，本身可能脏；改成“码 + 尾号 + 时间窗”：两边都有尾号且相同按 72 小时判定同一件，其它情况按 6 小时；已取件的记录不参与去重，允许下次同码再进来；命中重复时刷新时间/站点/原文，而不是静默丢弃。

## 开发难点

**1. 各快递公司、各驿站的取件码规则完全不统一**

同一个取件码，可能写成 `8-3-2048`、`C5-1227`、`12345678`，也可能夹在“取件码为 6-3-2048，请于 22 点前取件”这种句子里；中文和数字紧贴时正则的 `\b` 词边界会失效。再加上全角冒号、带空格分隔的码（`1 - 2 - 3056`）、超长数字串，一套规则覆盖不了。

处理方式：先做全角转半角 + 去空白的归一化，再走三级策略；码的形态校验独立成一个函数，规则改动不动主流程；解析不出时保留原文进“未识别”队列，让人工补录兜底，而不是把脏数据写进列表。

**2. 短信误判：把不是取件码的东西当成取件码**

典型场景是营销短信、银行通知、验证码短信里全是数字；还有同一包裹的多条短信（到站、催取、已取）会重复入库。

处理方式：正则之前先判“是不是快递短信”（公司名、驿站关键词、取件/包裹字样的白名单），不满足直接返回“不是快递短信”并丢弃；满足才进入抽取。重复问题用去重窗口解决（见上），并且“已取件”状态会解绑去重，避免下次同一个码被误判成重复。

**3. 权限适配：每个版本都在收紧**

短信读取（`READ_SMS` / `RECEIVE_SMS`）属于敏感权限，Android 13+ 通知权限（`POST_NOTIFICATIONS`）改为运行时申请，Android 12+ 的精确闹钟（`SCHEDULE_EXACT_ALARM`）需要用户单独授权，不给就只能降级为不精确闹钟。再加上小米 / OPPO / vivo 的自启动、后台限制，同一份代码在不同机型表现完全不同。

处理方式：权限按需申请、拒绝后功能降级而不是崩溃（没有通知权限照样能解析，只是不弹提醒）；首次启动回扫只读最近 7 天，避免一次拉全量短信；`QUERY_ALL_PACKAGES` 只用于检测目标 App 是否安装，未安装走 deeplink 降级到小程序或网页。

**4. 版本升级兼容：不能让用户升级后数据没了**

本地数据直接以 JSON 存在 SharedPreferences 里，字段增删时老数据反序列化会缺字段；`id` 自增在并发写入下可能撞号；签名不一致会导致必须卸载重装，用户数据直接清零。

处理方式：`PackageRecord.fromJson` 对所有字段给默认值，保证老 JSON 能读；新增 `id` 时先查重再自增；改数据只做 `copy()` 局部更新（比如改提醒时间不再 delete + add，避免顺序和 id 变化）；发版时 `versionCode` 单调递增，正式包固定签名，保证可直接覆盖安装。

## 快速开始

环境：JDK 17、Android SDK 35。

```bash
git clone https://github.com/cjajk/ParcelHub.git
cd ParcelHub
./gradlew assembleDebug
```

也可以用 Android Studio 直接打开工程，同步 Gradle 后运行。

快递查询功能需要在根目录 `local.properties` 里配置自己的快递100 密钥（或配置为 CI Secrets），仓库里不含任何密钥：

```properties
KD100_CUSTOMER=your_customer
KD100_KEY=your_key
```

不配置也能正常用取件码解析、快捷取件、提醒这些本地功能。

## 下载与 Release

- 正式包：[Releases](https://github.com/cjajk/ParcelHub/releases)
- 每次 push main 自动构建，可在 [Actions](https://github.com/cjajk/ParcelHub/actions) 页面下载 `parcel-hub-debug-apk` 产物

## Roadmap

- [ ] 取件码模板可配置，用户能自己补规则
- [ ] 支持更多驿站/快递柜的模板（妈妈驿站、兔喜、丰巢段落式短信）
- [ ] 包裹状态自动流转（到站 → 已取），减少手动标记
- [ ] 解析规则单元测试覆盖主流短信模板

## 提交与版本规范

提交信息统一用前缀，方便回溯：

| 前缀 | 用途 |
| --- | --- |
| `feat:` | 新增功能 |
| `fix:` | 修复问题 |
| `docs:` | 文档 |
| `refactor:` | 重构（不改行为） |
| `chore:` | 构建、依赖、杂项 |

一个提交只做一件事，不写“update”“修改一下”这类无意义信息；发版时打 tag（`v1.0.0`）并在 Release 里写变更说明；`versionCode` 每次发版递增，保证覆盖安装。

## 说明

- 本项目是个人学习练手项目，代码量不大但持续迭代，欢迎提 Issue。
- 短信内容只在本机解析和存储，不上传任何服务器；快递100 查询仅发送单号。
- 短信读取权限属于敏感权限，仅用于取件信息识别，请自行判断是否授予。

## License

[MIT](LICENSE)
