# uPerm IME

输入 Unicode 码点，直接上屏对应字符的 Android 输入法。输入语义放在纯 Kotlin 的 `:core`，Windows TSF 可复用同一套规则。

## 快速开始

1. 安装 APK，打开应用，点「启用输入法」，在系统设置中打开 **Unicode 码点输入法**。
2. 在任意输入框切换到该输入法。
3. 输入 `1F600`、`4E2D`、`U+4E2D`、`0x4E2D` 或 `\u4E2D`，按「上屏」或空格提交。空缓冲区时空格仍输入普通空格。

入口页可直接进入：更新、Unihan 数据、Unihan 查找、名称检索、字符属性、收藏备份、滚轮手感、键盘外观。键盘「快捷」面板提供常用操作和跳转。

界面支持中文/英文，随系统语言切换；Unicode 名称、字段名和字段值保持官方数据原样，不翻译。

## 能力一览

- **输入**：十六进制码点、滚轮浏览相邻字符、最近/收藏、剪贴板取字符、字符/码点/报告/多格式编码复制。
- **可选数据**：手动下载并校验 Unicode 18.0.0 的 Unihan.zip 与 UnicodeData.txt，本地建索引；不下载也能正常输入码点。
- **查找**：Unihan 全字段查找；按官方英文字符名称查找；属性页可按字段名或值筛选。
- **设置**：滚轮手感、键盘配色与字号、深色/浅色/跟随系统、收藏备份、canary/stable 更新通道。
- **更新**：元数据只从 GitHub API 读取，镜像只传 APK；按五段版本号的 `env` 段排序。

完整说明见 [`docs/FEATURES.md`](docs/FEATURES.md)；输入契约见 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)；构建与发布见 [`docs/BUILD.md`](docs/BUILD.md)。

## 模块

| 路径 | 职责 |
|---|---|
| `core/` | 纯 Kotlin：码点解析、输入状态、Unicode 元数据、Unihan/名称索引、编码输出；JUnit 覆盖。 |
| `android/` | Android IME、键盘 View、设置与查询页面、更新器。依赖 `:core`。 |
| `windows/` | 预留的 Windows TSF 目录，含 C ABI 契约；当前无构建产物。 |
| `buildSrc/` | 从 Git 提交数与 build-count 服务派生五段版本号。 |

## 构建与发布

```bash
./gradlew :core:test
./gradlew :android:testDebugUnitTest
./gradlew :android:lintRelease
./gradlew :android:assembleDebug
```

`master` 每次构建后滚动发布 `canary` prerelease；手动 `workflow_dispatch` 并设置 `publish_stable=true` 可发布正式版。Release 使用 org 共享 keystore；没有配置 secret 时本地只能出 debug 包。版本号与签名规则见 org 的 `RULES/VERSION.md` 与 `RULES/KEYSTORE.md`。
