# AutoFish — Android 自动钓鱼助手（开发预览版）

目标：Android 8.0+，重点适配 OnePlus 15 / ColorOS / Android 17 / arm64-v8a。

## 当前工程内容

- MediaProjection 屏幕采集前台服务。
- 无障碍手势点击模式（无需 Root）。
- `su -c input tap` Root 点击模式（需用户在 KernelSU 中授权）。
- 黄色、粉色、红色区域的基础 HSV 颜色识别器。
- 基于连续半径采样的速度估计与触发预测原型。
- 简单的控制界面和权限引导。

## 重要状态说明

这是 **0.1.0 开发预览工程，不是已验证可用的正式 APK**。当前圆圈识别使用通用 HSV 阈值和区域统计，尚未针对用户游戏的所有画面完成标定；目标半径、颜色阈值、点击窗口、触发坐标均需要通过实机录像逐帧校准。不要在正式游戏或有损失风险的场景中直接依赖自动点击。

## 构建

需要 JDK 17、Android SDK Platform 35、Android Build Tools 35.x 和 Gradle 8.9+（AGP 8.7.3）。在 Android Studio 打开本目录，等待 Gradle Sync 后选择 `Build > Build APK(s)`。

命令行：

```bash
gradle assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`。

## 首次运行

1. 安装 APK。
2. 根据界面提示开启 AutoFish 无障碍服务（普通模式必需）。
3. 选择普通模式或 Root 模式。Root 模式首次执行时，在 KernelSU 弹窗中明确授予本应用权限。
4. 点击开始识别，并允许屏幕录制。
5. 先观察识别状态与画面，完成校准后再启用自动操作。

## 后续开发里程碑

1. 从用户原始视频提取完整时间序列，校准实际游戏的黄色圈、粉色圈、完美区域与触控坐标。
2. 以圆环轮廓/霍夫圆检测替代简单颜色质心，加入 ROI 标定、置信度和遮挡处理。
3. 将粉色圈速度模型升级为鲁棒滤波与短时预测，增加误触保护、重新武装和连击统计。
4. 完成悬浮控制窗、参数页、日志导出、机型适配和耗电/延迟测试。
5. 在 Android 17 / ColorOS 实机完成权限、前后台、旋转、分辨率与 Root 注入验证后签名发布。

## 在 GitHub Actions 云端构建 APK（无需本地安装 Android SDK）

1. 将整个 `AutoFish` 目录上传到自己的 GitHub 仓库（仓库根目录应包含 `settings.gradle.kts`）。
2. 打开仓库的 **Actions** 页面，选择 **Build AutoFish APK**。
3. 点击 **Run workflow**；也可以推送到 `main` / `master` 分支自动触发。
4. 构建成功后，打开本次 workflow run 页面，在 **Artifacts** 下载 `AutoFish-debug-apk`。
5. 解压后安装 `app-debug.apk`。这是 debug 测试包，不是 Play 商店发布签名包。

注意：云端构建只负责编译。0.1.0 的识别算法仍是开发原型，必须在目标游戏和设备上实测校准后，才能评估自动判定效果。
