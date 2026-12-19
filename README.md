# 编号水印相机 (Serial Watermark Camera)

一个自用的水印相机：拍照时自动在照片右下角烧录一个**自动递增的编号**，每拍一张编号自动 +1。适合按序号连续拍照记录的场景（盘点、巡检、样品采集、现场取证等）。

提供**两个版本**：
- **安卓 App**（原生，Kotlin + CameraX + Compose）
- **网页版**（PWA，浏览器打开即用，可添加到主屏幕）

## 编号规则

编号格式 `X-Y-z`，例如 `1-1-a`：

| 部分 | 含义 | 规则 |
|------|------|------|
| X（大组） | 大组号 1,2,3… | 手动切换，不自动递增，可无限增长 |
| Y（子组） | 子组号 1,2,3… | 每拍完一张 `b` 自动 +1 |
| z（字母） | a / b | 每子组固定 2 张，拍完 b 子组+1 回到 a |

**递增示例：**

```
1-1-a → 1-1-b → 1-2-a → 1-2-b → 1-3-a → 1-3-b → ...
```

切换大组后：`当前 1-3-b → 下一大组 → 2-1-a`

编号状态持久化保存，重启后从上次位置继续。

## 目录结构

```
├── 编号水印相机/          # 安卓工程（Android Studio 打开此目录）
│   ├── app/
│   │   └── src/main/java/com/serialcam/app/
│   │       ├── MainActivity.kt        # 界面 + 拍照流程
│   │       ├── CameraViewModel.kt     # 状态管理
│   │       ├── SerialNumber.kt        # 编号模型（核心逻辑）
│   │       ├── SerialRepository.kt    # 状态持久化
│   │       ├── WatermarkRenderer.kt   # 水印烧录
│   │       └── PhotoSaver.kt          # 照片保存
│   └── ...
├── 水印相机网页版/         # 网页版（单文件 index.html）
├── 编号水印相机-v1.0.0.apk # 编译好的安卓安装包
└── README.md
```

## 功能特性

- ✅ 拍照实时预览，编号自动递增
- ✅ 编号烧录到照片右下角（白色大字 + 阴影）
- ✅ 可选显示日期、时间水印
- ✅ 手动切换大组 / 重置编号
- ✅ 编号状态持久化
- ✅ 安卓版保存到系统相册 `Pictures/SerialCam`，文件名带编号
- ✅ 无广告、无登录、无云同步，纯本地

## 技术栈（安卓版）

- Kotlin 2.0.21 + Jetpack Compose
- CameraX（拍照）
- DataStore（编号状态持久化）
- minSdk 26 / targetSdk 34

## 构建安卓版

用 Android Studio 打开 `编号水印相机/` 目录，或命令行：

```bash
cd 编号水印相机
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

## 使用网页版

直接打开 `水印相机网页版/index.html`（需 HTTPS 或 localhost 环境以启用摄像头），或访问已部署的在线版本。

## 许可证

MIT License
