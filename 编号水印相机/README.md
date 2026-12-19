# 编号水印相机 (Serial Watermark Camera)

一个自用的安卓水印相机 App：拍照时自动在照片右下角烧录一个**自动递增的编号**，每拍一张编号自动 +1。适合需要按序号连续拍照记录的场景（如盘点、巡检、样品采集等）。

## 编号规则

编号格式为 `X-Y-z`，例如 `1-1-a`：

| 部分 | 含义 | 规则 |
|------|------|------|
| X（大组） | 大组号，如 1、2、3… | 手动切换，不自动递增，可无限增长 |
| Y（子组） | 子组号，如 1、2、3… | 每拍完一张 `b` 后自动 +1 |
| z（字母） | a / b，每个子组固定 2 张 | 拍完 a 自动变 b，拍完 b 子组 +1 回到 a |

**递增示例：**

```
1-1-a → 1-1-b → 1-2-a → 1-2-b → 1-3-a → 1-3-b → ...
```

**切换大组**（点界面顶部按钮）：

```
当前 1-3-b → 点「下一大组」→ 2-1-a
当前 2-1-a → 点「上一大组」→ 1-1-a
```

编号状态会**持久化保存**，App 关闭重开后从上次的位置继续。

## 功能特性

- ✅ 实时相机取景（CameraX）
- ✅ 编号自动递增，状态持久化
- ✅ 编号烧录到照片右下角（白色大字 + 阴影，任何背景下都清晰）
- ✅ 可选显示日期、时间水印（设置里开关）
- ✅ 手动切换大组 / 重置编号
- ✅ 照片自动保存到系统相册 `Pictures/SerialCam`，文件名带编号（如 `Serial_1-2-a_20261219_203045.jpg`）
- ✅ 无广告、无登录、无云同步，纯本地

## 技术栈

- Kotlin + Jetpack Compose
- CameraX（拍照）
- DataStore（编号状态持久化）
- 最低 Android 8.0（API 26），目标 Android 14（API 34）

## 如何打包安装（二选一）

### 方式一：用 Android Studio（推荐，最简单）

1. 安装 [Android Studio](https://developer.android.com/studio)（会自动装好 JDK 和 Android SDK）
2. 打开 Android Studio → `File` → `Open` → 选择本项目的 `编号水印相机` 文件夹
3. 等 Gradle 自动同步完成（首次会下载依赖，需要联网，可能较慢）
4. 手机开启「开发者选项 → USB 调试」，用数据线连接电脑
5. 点击顶部绿色 ▶ 运行按钮，选择你的手机，即可安装运行

### 方式二：命令行打包 APK

前提：已安装 JDK 17 和 Android SDK。

```bash
# macOS / Linux
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

生成的 APK 在：`app/build/outputs/apk/debug/app-debug.apk`

把 APK 传到手机安装即可（需要在手机允许「安装未知来源应用」）。

## 使用说明

1. 打开 App，授予相机权限
2. 顶部显示当前编号，取景框对准目标
3. 点底部圆形快门拍照 → 照片自动保存到相册，编号自动 +1
4. 需要换大组时，点顶部「下一大组」按钮
5. 点左下角 ⚙ 进入设置，可开关时间/日期水印、重置编号

## 项目结构

```
编号水印相机/
├── app/
│   └── src/main/java/com/serialcam/app/
│       ├── MainActivity.kt        # 界面 + 拍照流程
│       ├── CameraViewModel.kt     # 状态管理
│       ├── SerialNumber.kt        # 编号模型（核心逻辑）
│       ├── SerialRepository.kt    # 状态持久化
│       ├── WatermarkRenderer.kt   # 水印烧录
│       └── PhotoSaver.kt          # 照片保存
└── ...（Gradle 配置等）
```

## 二次开发建议

- 想改编号规则 → 看 `SerialNumber.kt` 的 `next()` 方法
- 想改水印样式/位置 → 看 `WatermarkRenderer.kt`
- 想改字母数量（a/b/c…）→ 在 `SerialNumber.kt` 里扩展 letter 逻辑
