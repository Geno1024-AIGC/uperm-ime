# 构建与发布

## 本地构建

```bash
./gradlew :core:test
./gradlew :android:testDebugUnitTest
./gradlew :android:lintRelease
./gradlew :android:assembleDebug
```

`:core` 是纯 JVM 模块，测试不需要 Android SDK。Release 签名使用 org 共享 keystore；配置来自环境变量或 git-ignored 的 `local.properties`。没有配置 secret 时本地只能出 debug 包，规则见 org 的 `RULES/KEYSTORE.md`。

打包任务（包括失败的打包）会向 org 的 build-count 服务上报，使用 `BUILD_COUNT_URL` / `BUILD_COUNT_TOKEN`；`test` / `lint` 等只读任务不会上报。

## 版本

版本号固定为五段 `<major>.<minor>.<env>.<pack>.<sha8>`：

- `env` 是当前提交的提交数，也用作 `versionCode`。
- `pack` 来自 build-count 服务；`sha8` 是提交短哈希。
- 更新排序只比较 `env`；base / `pack` / `sha` 不参与投票。
- 解析使用不写死 base 的正则，先取 release `name`，失败再取 `tag_name`；解析失败必须报错，不能退化成「有更新就提示」。

完整规则见 org 的 `RULES/VERSION.md`。

## CI

`.github/workflows/build.yml`：

| Job | 触发 | 作用 |
|---|---|---|
| `verify` | push / PR / dispatch | core 测试、Android 单测、release lint。 |
| `release` | push / dispatch | 生成签名 release APK，输出版本号与文件名。 |
| `prerelease` | push / dispatch | 滚动发布 `canary` prerelease，更新同名 tag 与资产。 |
| `stable` | dispatch 且 `publish_stable=true` | 发布不可变 tag `v<version>` 的非 prerelease。 |

发布 stable：

```bash
gh workflow run build.yml -R Geno1024-AIGC/uperm-ime -f publish_stable=true
```

stable tag 已存在时直接跳过，不会替换已安装用户拿到的包。CI 会等待匿名 API 能看到已发布、非 prerelease 的 release 后才判定成功。

## 应用内更新

入口页「检查更新」进入更新页；更新页可选择 canary / stable。元数据只从 GitHub API 获取，APK 下载可走用户配置的镜像前缀，失败回退预置源。两通道各自记录忽略的版本，30 分钟内不重复检查。下载、安装与错误状态都有独立可见提示。
