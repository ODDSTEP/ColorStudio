# 色彩工坊 ColorStudio

一款轻量的原生 Android 取色与换色工具。既可以手动输入颜色并全屏预览，也可以从相册导入图片，用智能选区把某个元素抠出来，对元素取色、换色后保存成图片。

界面采用锤子风格（Smartisan OS）的设计语言：浅色 / 夜间双主题、空白区竖向纹理底纹、带自然投影的圆角卡片、按下变蓝的列表行、顶栏与底栏同色并向下/上投射阴影，操作路径清晰直接。

<p align="center">
  <img src="screenshots/01-picker-day.png" width="240" alt="取色页 · 日间">
  <img src="screenshots/04-workbench-day.png" width="240" alt="图片工作台 · 日间">
  <img src="screenshots/09-fullscreen.png" width="240" alt="全屏纯色预览">
</p>

---

## 功能特性

### 取色

- **多种输入方式**：HEX 色值、RGB 三个通道分别输入数值、R/G/B 渐变滑块、色盘 + 色相条、24 色预设色板，任意一种方式修改，其余数值实时联动
- **一键复制**：点击色值即可把 HEX 复制到剪贴板
- **全屏预览**：纯色铺满整屏，状态栏与导航栏跟随颜色自动适配图标明暗，点击即可关闭

### 图片工作台

- **导入本地图片**：从相册选取任意图片，自动缩放到合适尺寸
- **智能抠图选区**：点击图片中的某个元素，按颜色相似度自动选中连通区域，容差可调
  - 选区外区域自动压暗，边缘有白色描边，选中范围一目了然
- **精细调整**：画笔补选、橡皮擦修正、吸管取色、全选 / 反选 / 清除、边缘柔化
- **元素取色**：吸管点击任意像素取色；自动计算选区平均色，可一键设为目标色
- **元素换色**：
  - **保留明暗**：只替换色相与饱和度，原图的阴影、高光、过渡全部保留，换色后依然有立体感
  - **纯色填充**：整个选区直接填充为目标色
  - 支持强度调节，实时预览效果
- **输出**：撤销 / 重置 / 全屏预览结果 / 保存 PNG 到相册（`Pictures/ColorStudio`）

### 其他

- 日间 / 夜间双主题，左上角一键切换，选择会被记住
- 分组标题加粗并带展开三角，点击标题可折叠 / 展开对应卡片
- 图标与按钮支持长按显示名称或功能说明（深色圆角气泡，2.2 秒后自动消失）
- 纯原生实现，无第三方依赖，安装包不到 100 KB
- 空白区采用原厂竖纹底纹；卡片使用向下略重的柔和投影，顶栏与底栏同色并通过投影与内容区分层

## 截图

| 取色（日间） | 取色（夜间） | 色盘与精确输入 |
| :---: | :---: | :---: |
| ![取色日间](screenshots/01-picker-day.png) | ![取色夜间](screenshots/02-picker-night.png) | ![色盘与精确输入](screenshots/03-picker-wheel.png) |

| 图片工作台（日间） | 图片工作台（夜间） | 智能选区 |
| :---: | :---: | :---: |
| ![图片工作台日间](screenshots/04-workbench-day.png) | ![图片工作台夜间](screenshots/05-workbench-night.png) | ![智能选区](screenshots/07-selection.png) |

| 抠图工具列表 | 换色设置与输出 | 全屏纯色预览 |
| :---: | :---: | :---: |
| ![抠图工具列表](screenshots/06-tools-list.png) | ![换色设置与输出](screenshots/08-recolor-output.png) | ![全屏纯色预览](screenshots/09-fullscreen.png) |

## 下载与安装

1. 前往 [Releases](https://github.com/ODDSTEP/ColorStudio/releases/latest) 下载最新的 `ColorStudio-v*.apk`
2. 传输到 Android 手机，点击安装（首次安装需在系统设置中允许"安装未知来源应用"）

**系统要求**：Android 5.0 (API 21) 及以上。

## 使用说明

### 取色

1. 打开应用默认进入「取色」页
2. 在「精确输入」中直接输入 HEX 或 R/G/B 数值，也可以拖动滑块、点击色盘、点选预设色板
3. 点击色值卡片可复制 HEX；点击「全屏预览」进入沉浸式纯色预览

### 图片换色

1. 切换到「图片工作台」，点击「从相册选择」导入一张图片
2. 在「抠图工具」中选择「智能选区」，点击想要换色的元素；如果选区不完整，调大容差或改用画笔补选 / 橡皮擦修正
3. 在「选区取色」中查看元素当前颜色，需要时点击「用作目标色」
4. 在「换色处理」中设置目标颜色（色盘、色相条或 HEX 输入均可），选择「保留明暗」或「纯色填充」，调整强度后点击「应用换色」
5. 满意后点击「保存 PNG」，结果会保存到相册的 `Pictures/ColorStudio` 目录；也可先「全屏预览」查看大图，或「撤销」回到上一步

## 构建

项目不依赖 Gradle 与 AndroidX，直接使用 Android SDK 命令行工具链构建（`aapt2` → `javac` → `d8` → `zipalign` → `apksigner`）。

**环境要求**

- JDK 11 及以上
- Android SDK，包含 `platforms;android-34` 与 `build-tools;34.0.0`（其他较新版本也可，脚本会自动探测）

**构建步骤**

```bash
git clone https://github.com/ODDSTEP/ColorStudio.git
cd ColorStudio
export ANDROID_HOME=/path/to/android-sdk
bash build.sh
```

产物为项目根目录下的 `色彩工坊.apk`。

> 构建使用自动生成的本地调试签名（保存在 `keystore/debug.jks`，已被 `.gitignore` 忽略）。若此前安装过用其他密钥签名的版本，需先卸载再安装。

## 项目结构

```
ColorStudio/
├── AndroidManifest.xml          # 应用清单（包名、权限、Activity 声明）
├── build.sh                     # 一键构建脚本
├── src/com/example/colorstudio/
│   ├── MainActivity.java        # 主界面：取色页 + 图片工作台 + 主题切换
│   ├── FullscreenActivity.java  # 全屏预览（纯色 / 图片）
│   ├── ColorWheelView.java      # 自绘色盘（SV 方盘 + 色相条）
│   ├── ImageEditorView.java     # 图片画布：智能选区、画笔、橡皮、吸管、换色
│   ├── ColorUtils.java          # 颜色空间转换与像素运算
│   ├── Theme.java               # 日间 / 夜间主题令牌
│   ├── StripeDrawable.java      # 空白区竖纹底纹
│   ├── ShadowCardDrawable.java  # 卡片背景：原厂九宫格阴影 + 圆角描边卡面
│   ├── Ui.java                  # 通用控件工厂（卡片、列表行、滑块、按钮）
│   └── SimpleSeekBarListener.java
├── res/
│   ├── drawable/                # 矢量图标与启动图标
│   ├── drawable-xxhdpi/         # 卡片 / 顶栏 / 底栏阴影九宫格
│   └── values/                  # 字符串与主题样式
└── screenshots/                 # 界面截图
```

## 技术说明

- **零依赖**：仅使用 Android Framework API，不引入 AndroidX、Material Components 或任何第三方库
- **纯 Java + 自绘 View**：色盘、图片画布均为自定义 `View`，直接操作像素数组，选区与换色全部在本地完成，不上传任何图片
- **颜色算法**：
  - 智能选区基于种子点泛洪填充（BFS），按 RGB 欧氏距离与容差判断连通像素
  - "保留明暗"换色在 HSL 空间中完成：保留原像素的明度分量，替换为目标色的色相与饱和度，因此阴影与高光不会丢失
- **性能**：选区蒙版只在选区变化时重绘，换色复用像素缓冲数组，大图操作保持流畅

## 设计参考

界面的配色、标题栏、列表行、按压反馈与底栏样式参考了作者的另一项目 [SmartisanMusic-Revived](https://github.com/ODDSTEP/SmartisanMusic-Revived) 的设计体系。

## 许可

[MIT License](LICENSE)
