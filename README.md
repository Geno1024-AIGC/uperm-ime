# uPerm IME

一个“输入 Unicode 码点，输出对应字符”的输入法。第一版只做 Android IME；Unicode 的解析与缓冲逻辑放在纯 Kotlin 的 `:core`，Windows 侧按平台目录预留，后续接入 TSF 时不需要重做输入语义。

## 用法

1. 安装 APK，打开应用，点「启用输入法」，在系统设置里打开 **Unicode 码点输入法**。
2. 在任意输入框切换到该输入法。
3. 用屏幕键盘输入十六进制码点，例如 `1F600`、`4E2D`、`U+4E2D`、`0x4E2D` 或 `\u4E2D`。有效码点出现后，预览区左右显示相邻码点的字符，越远越小、越淡；左右拖动这个滚轮可连续滚动任意多格（每拖过一个字符宽度进一格，带轻微触感）；快速一甩会按抬手速度继续惯性滚动多格：用 60ms 以上窗口算「每秒滚过几格」，速度按指数衰减（摩擦力与速度成正比），限速到最多约 10 格且不超过手指实际滚动格数的 2 倍，最后平滑吸附到视觉上最近的一格；缓慢拖动不甩动、只做吸附。上面的码点会在滚动过程中同步改写（保留原来的前缀与位数）。滚轮下方固定四行左对齐显示该码点的英文区块名（附区块范围，如 `CJK UNIFIED IDEOGRAPHS (4E00..9FFF)`，范围由 `Character.UnicodeBlock` 二分查找得出）、Unicode 字符名、引入版本及官方发布日期（如 `Unicode 1.1 (1993-06)`），以及可选的 `Han` 行（手动下载 Unihan 数据后显示释义/拼音/粤拼/笔画/部首，如 `central · zhōng · yue:zung1 · 4 strokes · ⼁+3`）（区块/名称来自 `Character`，版本来自 Android 自带 ICU，发布日期查 `:core` 内的静态表，不额外引库、暂不做本地化）。按「上屏」（等效空格）或直接点按中间字符上屏。
4. 缓冲区为空时，空格键照常输入空格；`⌫` 在缓冲区为空时删除上一个字符。硬件键盘在缓冲区非空时也可以继续输入十六进制数字：`0-9 A-F`，退格、空格、回车、`Esc`（清空）。

顶行「快捷」按钮展开一排小面板：**粘贴字符**读取剪贴板首字符并跳到它的码点（代理项或超出范围会明确报错）；**复制码点**复制当前输入的原样文本（如 `U+4E2D`）；**收藏/取消收藏**切换当前码点；**最近**和**我的**分别列出最近使用与收藏的码点，点一下即可回到该码点。最近与收藏不设上限，去重后以紧凑字符串存在应用私有 SharedPreferences，不上传、不随 APK 分发；快捷面板展开时会同步计入键盘高度，不会压住底部按键。

键盘高度按屏幕高度自适应（横屏更紧凑）。三键导航底部的 IME 栏（收起键盘 / 切换输入法）由 `SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION` 让窗口延伸到该区域，再把系统送回的 bottom inset 作为 padding 预留并消耗掉；这样按键不会被盖住，预览区也不会重复留白。码点与滚轮字符用等宽字体；四行元数据（解析失败时第一行显示错误、后三行留空；未下载 Unihan 或无对应记录时 `Han` 行留空）同步计入键盘总高度，按键区高度不受它挤压，最底行不会被 IME 导航栏盖住；空间不足时按键区可上下滚动。静态提示句已移除：缓冲区为空时不显示任何附加文字，有效码点显示固定四行元数据。应用内 Activity 同样按系统栏 inset 预留顶部通知栏与底部导航栏空间，避免在高 targetSdk 的 edge-to-edge 窗口下被遮挡。

码点范围 `0..10FFFF`，代理项 `D800..DFFF` 不接受（它们不是独立字符）。码点超过 6 位十六进制后屏幕键盘停止接收；解析层最多接受 8 位（允许前导零）。无效输入有明确的错误提示，不会静默上屏。

## 模块

| 路径 | 职责 |
|---|---|
| `core/` | 纯 Kotlin JVM：码点解析、输入缓冲、状态模型、Unicode 发布日表、Unihan ZIP 解析与紧凑索引读写。无 Android / Windows API，JUnit 测试覆盖。 |
| `android/` | Android IME（`InputMethodService`）、屏幕键盘、启用向导 Activity。依赖 `:core`。 |
| `windows/` | 预留的 Windows TSF 目录，含 C ABI 契约头文件与接入说明；当前无构建产物。 |
| `buildSrc/` | 按 org 规范从 Git + build-count 服务派生五段版本号。 |

跨平台的输入契约见 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)。Windows 侧不会直接使用 JVM 字节码：它复用的是同一套 notation、错误分类与状态机语义，可移植到 C++/Kotlin-Native，也可通过进程边界调用同一个 core。

## 构建

```bash
./gradlew :core:test          # 解析逻辑，无需 Android SDK
./gradlew :android:testDebugUnitTest
./gradlew :android:assembleDebug
```

`BUILD_COUNT_URL` / `BUILD_COUNT_TOKEN` 与 keystore 配置来自环境变量或 git-ignored 的 `local.properties`；打包任务（含失败的打包）会向 org 的 build-count 服务上报，`test` / `lint` 等只读任务不会。版本号严格为 `<major>.<minor>.<env>.<pack>.<sha8>`，`versionCode = env`（提交数），见 org 的 `RULES/VERSION.md`。

Release 使用 org 共享 keystore，见 `RULES/KEYSTORE.md`；本地没有配置 secret 时只能出 debug 包。CI 见 `.github/workflows/build.yml`。

每次 master 打包都会滚动发布 GitHub Releases 的 `canary` prerelease（`Build` workflow 的 `Publish canary` job），标题与 APK 资产名里带五段版本号。

应用内更新按 org 规范走通道 A：元数据只从 `api.github.com` 读，镜像仅用于 APK 文件传输；只比版本号里的 `env`（提交数），解析失败明确报错。入口页的「检查更新」按钮进入更新页，页面进入时自动检查（30 分钟内不重复），可忽略版本、选下载源、下载并安装。下载先写 `.part` 再校验长度与 ZIP 头后原子落盘，经 `FileProvider` 交给系统安装器。

查找汉字走独立的 Unihan 查找页：顶行「快捷」→「查找」，入口页也有同名按钮；默认「全部字段」，覆盖 Unihan 18.0.0 全部 99 个字段（释义、拼音、日文、韩文、字典索引、来源映射、变体等），也可在下拉框里选具体字段名筛选。结果逐条显示命中的字段名和字段值，例如 `kDefinition: central; center, middle`、`kJapaneseKun: なか`。拼音会去掉声调（`zhōng` 也能用 `zhong` 搜到），部首可输 `2.3` 或显示出的 `⼁`。点结果会把码点一次性交给输入法，下次进入输入框时自动填好，按「上屏」即可；不下载 Unihan 时查找页会提示先去下载。

字符属性页从入口页「字符属性」或键盘「快捷」→「属性」进入：输入字符（`中`、`😀`）或码点（`4E2D`、`U+4E2D`）即自动查询，无需点按钮；短暂延迟后显示 Unicode 区块/字符名/引入版本与发布日期，以及该码点在 Unihan 中的**全部字段**（按字段名排序，例如 `kDefinition:`、`kJapaneseKun:`、`kIRG_GSource:`；点任意字段会弹出该 `k` 属性的中文说明、类别、引入版本和当前值，IRG 来源字段还会注明 `G0` 等提交源的具体含义）；未下载 Unihan 时只显示 Unicode 基础信息并明确提示。页面提供复制字符、复制码点、收藏和「交给输入法」；若从键盘当前码点进入会自动填入并查询。

Unihan 数据是可选、手动的：入口页的「Unihan 汉字数据」进入设置页，点「下载（约 8 MB）」从 Unicode 官方取固定版本 `18.0.0` 的 `Unihan.zip`，校验字节数与 SHA-256 后在本机生成包含全部字段的紧凑 TSV 索引（每个码点一行，原始字段值与去声调后的可搜索文本各一份），随即删除原始 ZIP；下载、生成和失败清理都走 `.part` + 原子落盘，失败保留旧数据并显示明确错误。输入法服务创建时在后台预载索引，CJK 码点的 `Han` 行显示释义/拼音/粤拼/笔画/部首，非 CJK 或无记录时该行留空；设置页可重新下载或「删除本机数据」，删除缓存后再次渲染时 `Han` 行清空。索引保存在应用私有 `filesDir/unihan`，不随 APK 分发，也不会自动更新。从只保留 5 个字段的旧版本升级后，需要重新下载一次以生成全字段索引。

## 已知限制

- 屏幕键盘是程序化 View，不含皮肤/主题设置、剪贴板读码点、字符名称检索或常用字符表。
- 硬件键盘只有在缓冲区非空时才接管按键，避免抢走普通输入。
- 控制字符（如 `000A`）可以解析，但是否可见取决于目标应用。
