# 函数图像字母工坊

用函数曲线“画”字母的互动小工具。输入一串字母或数字，它会把每个字符拆成直线、圆弧、二次贝塞尔、正弦等图元，换算成分段函数和参数方程，在坐标网格里逐个描出来。

- **网页版**：单个 HTML 文件，零外部依赖，浏览器双击即用。
- **安卓版**：WebView 离线壳，约 1 MB，Android 7.0+（minSdk 24），不申请任何权限。

<p align="center"><img src="icon.png" width="120" alt="应用图标"></p>

## 功能

- **输入即画**：支持 A–Z、a–z、0–9 和空格，最多 120 个字符；带描线动画，可点 ↻ 重播。
- **点选查方程**：点画布上的任意字符，底部列出它当前的分段函数 / 参数方程。
- **单字 / 整串移动**：按住单个字母拖动（上下左右都行）；开「整串」后拖任意字母或方向键，整串一起动，两层偏移可以叠加。
- **导入函数**：粘贴多行方程（`y = f(x)`、`x = c`、参数方程 `x = f(t), y = g(t)`、二次贝塞尔，支持取值区间），内置「波浪与圆」「心形曲线」示例；导入的曲线也能直接拖动。
- **撤回 / 重做**：最多 60 步（也支持 Ctrl+Z / Ctrl+Y）。
- **图层开关**：网格 / 描点 / 方程一键开关。
- **缩放与平移**：双指捏合或滚轮缩放（10%–800%），双指可同时平移，一键复位。
- **可收起的方程面板**：默认收起，选中字母自动展开，不挡画布。
- **液态玻璃界面**（v1.7）：顶栏、方程面板和弹窗是悬浮在画布上的折射玻璃，带边缘倒角折射与轻微色散（纯单文件实现，不支持的浏览器自动退回普通毛玻璃）。

## 截图

| 主界面 | 选中字母 | 导入函数 |
| --- | --- | --- |
| ![主界面](screenshots/main.png) | ![选中字母](screenshots/selected.png) | ![导入函数](screenshots/import.png) |

## 下载与使用

- **安卓版**：到 [Releases](../../releases) 下载最新的 `FuncLetter-v1.7.2.apk`，安装即可（完全离线、无权限）。
- **网页版**：下载 [`docs/index.html`](docs/index.html) 用浏览器打开。
- **在线试玩**：https://w173637.github.io/func-letter-workshop/

## 目录结构

```
├── docs/index.html         v1.7.2 单文件网页（与安卓 assets 内的同一份，也是 GitHub Pages 站点）
├── android/                安卓工程源码
│   ├── AndroidManifest.xml 清单（包名 com.letterlab.funcgraph，minSdk 24 / targetSdk 34，无权限）
│   ├── src/                全屏 WebView 外壳 + 剪贴板 JS 桥
│   ├── res/                图标、启动画面、深色主题
│   ├── assets/index.html   网页本体
│   ├── make_icon.py        程序化生成全部图标（深蓝底 + 青色正弦曲线 + 琥珀描点）的脚本（PIL）
│   └── build.sh            命令行打包脚本
├── screenshots/            截图
└── icon.png
```

## 自己打包（可选）

`build.sh` 只依赖命令行工具，不依赖 Android Studio：

1. JDK 11+
2. Android build-tools 34.x（`aapt2`、`d8`、`zipalign`、`apksigner`）
3. Android 14 (API 34) 的 `android.jar`
4. [`ecj-3.29.0.jar`](https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.29.0/ecj-3.29.0.jar)，放到 `android/tools/`

```bash
cd android
BT=/path/to/build-tools/34.0.0 \
AJAR=/path/to/platforms/android-34/android.jar \
bash build.sh
```

产物在 `android/build/FuncLetter-v1.7.2.apk`。签名默认使用 `android/release.keystore`（不存在时脚本会自动生成一个自签名密钥库，可用 `KS` / `KS_ALIAS` / `KS_PASS` 环境变量换成自己的）。想改内容：替换 `android/assets/index.html` 即可（要改图标就改 `make_icon.py` 里的配色 / 曲线参数后重新运行 `python3 make_icon.py`）。

## 版本记录

| 版本 | versionCode | 更新内容 |
| --- | --- | --- |
| v1.7.2 | 15 | 去掉默认输入的「AZUSA」，首次打开为空（占位提示改为「输入字母或数字」） |
| v1.7.1 | 14 | 应用图标改回最初版：深蓝底 + 青色正弦曲线 + 琥珀描点（程序化绘制），重新生成传统 / 圆形 / 自适应图标与启动画面 Logo；功能与内置网页同 v1.7 |
| v1.7 | 13 | 全新液态玻璃界面（折射 / 色散玻璃顶栏、面板、弹窗）；顶栏压缩为 3 行；画布背景加柔和极光色；提示条改为底部浮动玻璃药丸 |
| v1.6 | 12 | 方程面板可收起 / 展开：默认收起、选中字母自动展开、取消选中自动收起，画布可用高度变大 |
| v1.5 | 11 | 新增撤回上一步 / 撤回撤回（60 步，Ctrl+Z / Ctrl+Y）；移动范围放宽（偏移上限 999 格、最小缩放 10%、视野下限 ±6 格、双指缩放可平移） |
| v1.4 | 10 | 修复移动字母时画面震动（自动缩放只按基准字形计算、面板高度固定、画布尺寸变化即时重建分辨率） |
| v1.3 | 9 | 新增「整串」模式：整串字母一起上下左右移动，与单字偏移叠加 |
| v1.2 | 8 | 单字母独立拖动（上下左右）+ 方向键 / 偏移读数清零；导入的函数曲线可拖动 |
| v1.1 | 7 | 字母可上下移动（整串垂直平移，已被 v1.2 取代） |
| v1.0 | 6 | 首个正式版：单文件网页 + 离线安卓版（Android 7.0+，不申请权限）；输入即画、描线动画、点选查方程、图层开关、缩放平移、导入函数 |