# Windows IME（预留）

这里现在**没有可构建的 Windows 输入法**。本目录只固定未来接入 TSF 时的边界，避免 Windows 侧重新发明一套 Unicode 输入语义。

## 已固定的契约

- 输入 notation、错误分类与缓冲语义见 [`../docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md)。
- C ABI 头文件：[`include/uperm_unicode.h`](include/uperm_unicode.h)。字段和 `UnicodeParseError` 一一对应；未来 C++/TSF 实现或 Kotlin/Native 桥接都必须满足它。
- 解析逻辑只有一个来源：`:core`。port 到 C++ 时按头文件实现并跑同一组契约用例；用 Kotlin/Native 时直接复用 core 源码。不要从 `android/` 复制字符串或按键处理。

## 规划中的布局

```
windows/
  include/uperm_unicode.h     # 已存在：C ABI 契约
  tsf/                        # 未来：TSF COM DLL（候选、组成串、commit）
  tests/                      # 未来：与 core 对齐的解析契约测试
  CMakeLists.txt              # 未来：MSVC 构建入口
```

Windows 侧需要自己实现的部分：TSF 注册与 COM 激活、键位处理、组成串/候选 UI、把 `UPERM_PARSE_RESULT` 的 UTF-16 结果插入目标文本。协议层的字符输出始终是 UTF-16 code units（辅助平面为代理对），与 `UnicodeParser.parse()` 的 `character` 一致。

CI 当前只验证 Android 与 core；Windows 工程加入后再扩展 matrix。
