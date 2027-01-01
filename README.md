# 色彩工坊 ColorStudio

一款轻量的原生 Android 取色与换色工具。既可以手动输入颜色并全屏预览，也可以从相册导入图片，用智能选区把某个元素抠出来，对元素取色、换色后保存成图片。

界面采用锤子风格（Smartisan OS）的设计语言：日间 / 夜间双主题、空白区竖向纹理底纹、带自然投影的圆角卡片、按下变蓝的列表行、顶栏与底栏同色并向下/上投射阴影，操作路径清晰直接。

<p align="center">
  <img src="screenshots/00-icon.png" width="96" alt="色彩工坊图标">
</p>

<p align="center">
  <img src="screenshots/01-picker-day.png" width="240" alt="取色页 · 日间">
  <img src="screenshots/04-workbench-day.png" width="240" alt="图片工作台 · 日间">
  <img src="screenshots/09-fullscreen.png" width="240" alt="全屏纯色预览">
</p>

---

## 功能特性

### 取色

- **多种输入方式**：HEX 色值、RGB 三个通道分别输入数值、R/G/B 渐变滑块、色盘 + 色相条、24 色预设色板，任意一种方式修改，其余数值实时联动
- **色盘按住拖动取色**：按住色盘可实时取色，拖到哪个位置就取哪个位置的颜色；按住期间页面不会跟着滚动（图片工作台里的目标色色盘同样支持）
- **一键复制**：点击「复制 HEX」按钮把当前 HEX 复制到剪贴板
- **全屏预览**：纯色铺满整屏，状态栏与导航栏跟随颜色自动适配图标明暗，点击即可关闭

### 图片工作台

- **导入本地图片**：从相册选取任意图片，自动缩放到合适尺寸
- **智能抠图选区**：点击图片中的某个元素，按颜色相似度自动选中连通区域，容差可调
  - 选区外区域自动压暗，边缘有白色描边，选中范围一目了然
- **精细调整**：画笔补选、橡皮擦修正、吸管取色、全选 / 反选 / 清除、边缘柔化
- **元素取色**：吸管点击任意像素取色；自动计算选区平均色，可一键设为目标色
- **元素换色**：
  - **保留明暗**：替换为目标色的色相与饱和度，同时保留原像素的明度，原图的阴影、高光、过渡不会丢失
  - **纯色填充**：整个选区直接填充为目标色
  - 支持强度调节
- **输出**：撤销 / 重置 / 全屏预览结果 / 保存 PNG 到相册（`Pictures/ColorStudio`）
- **内存管理**：换图、撤销、重置时即时回收不再使用的位图与撤销快照，连续加载大图的内存峰值显著降低

### 界面与体验

- **拟物应用图标**：Smartisan 原厂气质的调色盘 + 画笔图标（木质调色盘、五团厚颜料与斜搭的画笔），提供各密度 PNG 与 Android 8+ 自适应图标；README 中展示的 `screenshots/00-icon.png` 是 1024×1024 透明底 PNG（主体占比 92%、居中构图），同目录另提供 `screenshots/00-icon-512.png`（512×512、约 351 KB，满足 512 KB 上传限制）；可另存后用作桌面图标、启动页或宣传图
- **日间 / 夜间双主题**：左上角一键实时切换，选择会被记住；切换时**不重载页面**——当前标签页、滚动位置、当前颜色、目标颜色、抠图工具、容差 / 笔刷 / 换色强度，以及已载入的图片、选区和撤销记录全部保留
- **锤子风格层次**：空白区采用原厂竖纹底纹；卡片使用带自然投影的圆角卡面；顶栏与底栏同色并通过投影与内容区分层；分组标题为静态灰字标题（无展开三角、不折叠）
- **长按提示**：图标与按钮支持长按显示名称或功能说明（深色圆角气泡，2.2 秒后自动消失）
- **崩溃日志**：应用崩溃闪退后，下一次打开会先弹出崩溃日志提示，可一键复制日志、导出为日志文件（`Download/ColorStudio/`），或直接进入软件
- **纯原生实现**：无第三方依赖，安装包约 70 KB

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

1. 前往 [Releases](https://github.com/ODDSTEP/ColorStudio/releases/latest) 下载最新的 `ColorStudio-v*.apk`（当前版本 v2.0.3）
2. 传输到 Android 手机，点击安装（首次安装需在系统设置中允许“安装未知来源应用”）

**系统要求**：Android 5.0 (API 21) 及以上。

## 使用说明

### 取色

1. 打开应用默认进入「取色」页
2. 在「精确输入」中直接输入 HEX 或 R/G/B 数值，也可以拖动滑块、在色盘上按住拖动、拖动色相条或点选预设色板
3. 点击「复制 HEX」复制色值；点击「全屏预览」进入沉浸式纯色预览
4. 点击左上角月亮 / 太阳图标切换日间 / 夜间模式，切换后停留在当前位置

### 图片换色

1. 切换到「图片工作台」，点击「从相册选择」导入一张图片
2. 在「抠图工具」中选择「智能选区」，点击想要换色的元素；如果选区不完整，调大容差或改用画笔补选 / 橡皮擦修正
3. 在「选区取色」中查看元素当前颜色，需要时点击「设为目标色」
4. 在「换色处理」中设置目标颜色（色盘、色相条或 HEX 输入均可），选择「保留明暗」或「纯色填充」，调整强度后点击「应用换色」
5. 满意后点击「保存 PNG」，结果会保存到相册的 `Pictures/ColorStudio` 目录；也可先「全屏预览」查看大图，或「撤销」回到上一步

### 崩溃日志

如果应用意外闪退，下次启动时会先弹出「上次运行发生崩溃」提示：

- **复制日志**：把崩溃信息复制到剪贴板
- **导出日志文件**：保存到 `Download/ColorStudio/色彩工坊-崩溃日志-时间.txt`
- **直接进入软件**：关闭提示并清除本次日志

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
├── AndroidManifest.xml          # 应用清单（包名、权限、Application / Activity 声明）
├── build.sh                     # 一键构建脚本
├── src/com/example/colorstudio/
│   ├── App.java                 # Application：全局崩溃捕获与崩溃日志读写
│   ├── MainActivity.java        # 主界面：取色页 + 图片工作台 + 主题切换 + 崩溃提示弹窗
│   ├── FullscreenActivity.java  # 全屏预览（纯色 / 图片）
│   ├── ColorWheelView.java      # 自绘色盘（SV 方盘 + 按住拖动取色）
│   ├── ImageEditorView.java     # 图片画布：智能选区、画笔、橡皮、吸管、换色
│   ├── ColorUtils.java          # 颜色空间转换与像素运算
│   ├── Theme.java               # 日间 / 夜间主题令牌
│   ├── StripeDrawable.java      # 空白区竖纹底纹
│   ├── ShadowCardDrawable.java  # 卡片背景：原厂九宫格阴影 + 圆角描边卡面
│   ├── Ui.java                  # 通用控件工厂（卡片、列表行、滑块、按钮）
│   ├── IconHint.java            # 长按提示气泡
│   └── SimpleSeekBarListener.java
├── res/
│   ├── drawable/                # 矢量功能图标
│   ├── drawable-xxhdpi/         # 卡片 / 顶栏 / 底栏阴影九宫格
│   ├── mipmap-*/                # 应用图标（各密度 PNG + 自适应图标前景）
│   ├── mipmap-anydpi-v26/       # Android 8+ 自适应图标
│   └── values/                  # 字符串与主题样式
└── screenshots/                 # 界面截图与应用图标预览
```

## 技术说明

- **零依赖**：仅使用 Android Framework API，不引入 AndroidX、Material Components 或任何第三方库
- **纯 Java + 自绘 View**：色盘、图片画布均为自定义 `View`，直接操作像素数组，选区与换色全部在本地完成，不上传任何图片
- **颜色算法**：
  - 智能选区基于种子点泛洪填充，按 RGB 距离与容差判断连通像素
  - “保留明暗”换色在 HSL 空间完成：替换为目标色的色相与饱和度，保留原像素的明度，因此阴影与高光不会丢失
- **性能**：选区蒙版只在选区变化时重绘，换色复用像素缓冲数组
- **手势**：色盘与图片画布在按下时调用 `requestDisallowInterceptTouchEvent(true)`，避免外层 ScrollView 抢走拖动导致“拖一半就不动、页面跟着滚”

## 开发记录与数据

项目的开发过程统计（跨度天数、实际开发天数、代码行数、版本迭代、集中打磨轮次、需求沟通条数等）由独立仓库维护：

- 仓库：[ODDSTEP/ColorStudio-dev-stats](https://github.com/ODDSTEP/ColorStudio-dev-stats)
- 数据文件：`dev_stats.json`（可直接拉取）
- 在线数据页：https://oddstep.github.io/ColorStudio-dev-stats/
- 记录文件：`CHANGELOG.md`（逐版本开发记录）

每次同步本仓库到 GitHub 时，也同步更新该统计仓库：

1. 在统计仓库目录重新生成数据：
   `python3 scripts/gen_stats.py --repo ../ColorStudio --session <会话.jsonl> --out .`
2. 提交并推送两个仓库（主仓库的代码 / 文档 / 截图 / Release / Tag，以及统计仓库的 `dev_stats.json`、`CHANGELOG.md`、`README.md` 统计表、`index.html`、`history.json`）

## 设计参考

界面的配色、标题栏、列表行、按压反馈与底栏样式参考了作者的另一项目 [SmartisanMusic-Revived](https://github.com/ODDSTEP/SmartisanMusic-Revived) 的设计体系。

## 许可

[MIT License](LICENSE)
