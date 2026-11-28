# 输入契约与平台边界

## 语义（与平台无关）

用户在缓冲区里输入一段 Unicode notation，IME 把它解析成一个码点并提供上屏。

- 接受的 notation：裸十六进制（`1F600`）、`U+` / `u+`（`U+1F600`）、`0x`（`0x4E2D`）、`\u` / `\U`（`\u4E2D`）。大小写不敏感，允许首尾空白。
- 不接受十进制、字符名称、UTF-8 字节序列。十六进制与十进制无法从纯数字串区分，第一版固定按十六进制解释。
- 合法码点 `0..10FFFF`；`D800..DFFF` 是 UTF-16 代理项，不单独上屏。辅助平面码点输出长度为 2 的 UTF-16 代理对（例如 `1F600` → 😀）。
- 解析错误分为 `EMPTY / INVALID_HEX / TOO_MANY_DIGITS / OUT_OF_RANGE / SURROGATE`。平台负责本地化文案；错误不能退化成「有字符就上屏」。
- 输入缓冲最多 6 位十六进制（UI 层），解析层最多 8 位以便接受前导零；`maxHexDigits` 可在纯 Kotlin 引擎里调整，不影响平台代码。

## core API（Kotlin，`com.geno1024.ai.upermime.core`）

```
UnicodeParser.parse(input: String): UnicodeParseResult
  Success(codePoint: Int, character: String)
  Failure(error: UnicodeParseError)

UnicodeInputEngine
  state(): UnicodeInputState   // raw / hex / result / character / error / canCommit
  appendHexDigit(digit: Char): Boolean
  startPrefix(prefix: String)  // "U+" / "0x" / "\\u"，替换现有缓冲
  backspace()                  // 可以删掉前缀本身
  clear()
UnicodeInputState(raw, hex, result)
```

引擎没有副作用和平台依赖；同一个类可以在 Android 单元测试与 JVM 上的契约测试里跑。Windows 若移植到 C++，按 `windows/include/uperm_unicode.h` 实现同一语义；若用 Kotlin/Native，则直接复用 core 源码。两种方式都必须满足 `core/src/test` 里的用例。

## Android 侧

```
UnicodeImeService (InputMethodService)
 ├─ 持有 UnicodeInputEngine（每个输入会话重置）
 ├─ onCreateInputView → UnicodeKeyboardView（预览 + 十六进制键盘）
 ├─ onKeyDown：仅缓冲区非空时接管 0-9 A-F / Del / Space / Enter / Esc
 └─ InputConnection：commitText(字符)，空缓冲区时 Space/Enter/Del 透传给应用
```

`UnicodeKeyboardView` 只渲染 `UnicodeInputState` 并把按键转成 `KeyAction`；它不解析码点。这样以后换 Compose 键盘或 Windows UI 时，解析层不用动。

## Windows 侧（预留）

Windows 输入法通常使用 TSF（Text Services Framework）。`windows/` 目前不参与 Gradle 构建，只固定两件事：

1. `windows/include/uperm_unicode.h`：C ABI 的解析契约，字段与错误分类对齐 core。
2. `windows/README.md`：TSF 模块的目录规划，以及「只复用输入语义、不复用 Android UI 代码」的边界。

后续实现时新增 `windows/tsf/`（com DLL + TSF text service），并把 `windows/tests/` 的契约测试跑进 CI；不要从 Android 模块复制解析代码。

## 版本与分发

版本由 `buildSrc/.../Versioning.kt` 在配置期生成：五段 `<base>.<env>.<pack>.<sha8>`，`env = git rev-list --count HEAD`，`pack` 来自 build-count 服务，`versionCode = env`。配置期开启计数，因此不能启用 configuration cache。只在打包任务上报；`test`、`lint`、`printVersionName` 不消耗 pack。
