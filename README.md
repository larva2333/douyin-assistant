# 抖音助手

一个通过 Android 无障碍服务运行的抖音内容过滤原型。应用不会修改抖音安装包，也不会读取账号密码或调用抖音网络接口。

当前版本：`v0.14.0`

## 功能

- 在抖音“不感兴趣”原因页中学习作者、音乐、话题、具体原因和题材。
- 按作者、音乐、文案或内容类型自动识别并跳过下一条内容。
- 自动跳过只在当前前台窗口确认为视频播放页时触发；评论面板、搜索页、个人主页和后台窗口不会误触。
- 快捷屏蔽直播、图文和文章，也可以添加自定义题材。
- 提供“跳过记录”和“关键词规则”两个标签页，用来查看命中记录、编辑规则、启停规则和清空历史。
- 辅助功能被关闭或停止运行时，在通知栏留下一条常驻提醒，点按打开应用，展开后可点“去开启辅助功能”直达无障碍设置；服务恢复后提醒自动消失。
- 所有规则、历史和开关状态只保存在本机。

## 系统要求

- Android 7.0（API 24）或更高版本。
- 官方抖音或抖音极简版。
- 首次使用时需要手动开启无障碍服务。

不同抖音版本和手机系统的界面可能不同。如果原因页没有向无障碍服务暴露可读取的选项文本，应用将无法学习对应关键词。

## 安装

### 方式一：直接安装 APK

1. 打开 [Releases](https://github.com/larva2333/douyin-assistant/releases/latest)，下载最新的 `DouyinAssistant-v0.14.0-debug.apk`。
2. 在手机上允许浏览器或文件管理器安装未知来源应用。
3. 安装并打开“抖音助手”。
4. 点击“辅助功能”右侧的“去开启”，进入系统无障碍设置。
5. 找到“抖音助手”，开启无障碍服务。
6. 返回应用，确认首页显示“辅助功能 · 已开启”。

### 方式二：使用 ADB

```powershell
adb install -r .\DouyinAssistant-v0.14.0-debug.apk
```

安装后仍需按照上一步手动开启无障碍服务。

## 使用说明

### 开启自动跳过

在首页标签栏上方的控制卡中，将“关键词自动跳过”切换为“已启用”。关闭后应用仍会记录规则，但不会自动滑动视频。

### 屏蔽内容类型

同一张控制卡中的“不想看的题材”可以快捷选择：

- 直播
- 图文
- 文章

点击“自定义”可以添加其他题材。添加后的题材会显示在快捷选项下方，可单独启用或移除。题材规则始终留在该区域，不会混入普通关键词列表。

### 学习“不感兴趣”原因

1. 在抖音中长按当前视频。
2. 选择“不感兴趣”。
3. 进入原因页后勾选作者、音乐、话题、具体原因或题材。
4. 提交选择。
5. 打开“抖音助手”的“关键词规则”标签页，确认规则已保存。

应用会把从原因页学到的内容整理成本地规则。后续视频再次命中时，应用快速上滑到下一条内容，并在“跳过记录”标签页中写入命中关键词、作者和文案。

### 管理规则

在“关键词规则”标签页可以：

- 添加普通文本关键词。
- 启用或停用作者、音乐和文本规则。
- 编辑或删除普通关键词。
- 查看最近的学习来源。

“跳过记录”标签页最多显示最近 50 条记录，并支持清空全部历史。

## 从源码构建

### 环境

- JDK 17
- Android SDK Platform 36
- Android SDK Build Tools 36

请先在 `local.properties` 中配置 Android SDK，或设置 `ANDROID_HOME`：

```properties
sdk.dir=C\:\\path\\to\\android-sdk
```

### Windows

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat assembleDebug
```

### macOS / Linux

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_SDK_ROOT="$ANDROID_HOME"
./gradlew assembleDebug
```

构建产物位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

运行 Lint：

```powershell
.\gradlew.bat lintDebug
```

可以覆盖构建版本号：

```powershell
.\gradlew.bat assembleDebug -PappVersionName=v0.14.1 -PappVersionCode=20261018
```

## GitHub Actions 自动发布

仓库包含 `.github/workflows/release.yml`。推送以 `v` 开头的 tag 会触发自动构建：

```powershell
git tag v0.14.1
git push origin v0.14.1
```

Workflow 会：

1. 使用 JDK 17 和 Android SDK 36 构建 Debug APK。
2. 运行 Android Lint 并校验 APK 签名。
3. 生成 SHA-256 校验文件。
4. 创建或更新同名 GitHub Release，并上传 APK 与校验文件。

## 权限与隐私

- 应用仅申请无障碍、通知和开机自启三项权限。
- 通知权限只用于“辅助功能失效”的常驻提醒，不会推送其它内容。
- 应用没有 `INTERNET` 权限，不会上传规则、观看记录或任何账号数据。
- 规则、跳过历史和设置保存在应用私有的 `SharedPreferences` 中。
- 卸载应用会同时清除本地规则和记录。

## 已知限制

- 抖音更新界面后，无障碍节点或原因页文本可能变化，需要同步适配。
- 自动跳过依赖无障碍手势；部分定制系统、折叠屏、横屏或平板布局可能需要额外调整。
- 抖音的提交按钮不总会产生点击事件，因此应用也会在原因页关闭时提交已经截获的选择。
- 失效提醒依赖后台定时巡检。MIUI/HyperOS 等系统若禁止应用自启动或限制后台运行，巡检会延迟甚至不触发，此时只有关闭辅助功能的那一刻能立刻提醒。
- 该实现只处理官方抖音与抖音极简版包名：`com.ss.android.ugc.aweme` 和 `com.ss.android.ugc.aweme.lite`。

## 项目结构

```text
app/src/main/java/com/yuhaojun/douyinadskipper/
├── MainActivity.java                     # 首页、记录和规则管理
├── DouyinAdSkipAccessibilityService.java # 抖音节点识别与自动跳过
├── SkipBanner.java                       # 跳过时在视频上滑入的自绘横幅
├── ServiceWatchdog.java                  # 后台巡检辅助功能是否还活着
├── ServiceWatchdogReceiver.java          # 巡检闹钟与开机广播入口
├── ServiceGuardNotifier.java             # 失效时的常驻通知
├── RulesStore.java                       # 本地规则和历史存储
├── Diagnostics.java                      # 运行状态和诊断
└── UiKit.java                            # 基础界面组件
```
