# WebTV 启动器（当贝 H5 Pro / 安卓电视盒子通用）

一个极简 Android 应用：打开就是全屏 WebView，直接加载局域网里的 WebTV 网页。
装在盒子上后，桌面一个图标，遥控器一键进入，不用再输 IP 地址。

## ✅ APK 已编译完成，直接安装即可

本目录下的 `WebTV-H5Pro.apk` 已通过 GitHub Actions 云端编译并下载到本地（约 19KB，已验证结构完整、签名齐全）。
内置地址为 `http://192.168.31.134:8080/`，直接拷到盒子上安装就能用，无需再编译。

- GitHub 仓库：https://github.com/masonacezllk/webtv-launcher
- 如果以后电脑 IP 变了：盒子里按遥控器「菜单」键改地址即可，不用重装、也不用重新编译。
- 如果以后改了源码想重新编译：代码已推送到上述仓库，每次 push 会自动触发 Actions，产物在 Actions 运行页的 Artifacts 里下载。

## 为什么需要它

电视盒子用遥控器输 `http://192.168.31.134:8080` 很痛苦。这个 APK 把地址写进去（且可随时改），
并做了几件事：

- 全屏、防休眠，视频播放不黑屏
- 处理了网页里的视频全屏按钮（盒子原生全屏生效）
- 返回键：先退视频全屏 → 再退网页上层 → 最后退出
- 遥控器方向键直接驱动网页的焦点导航
- 电脑 IP 变了，按遥控器「菜单」键改地址即可，不用重装
- 禁用了缓存，每次打开都是最新网页

## 编译 APK（本机不需要 Java / Android SDK）

用 GitHub Actions 云端编译：

1. 在 GitHub 新建一个空仓库（比如叫 `webtv-launcher`）
2. 把本目录（`webtv-android`）里的**全部文件和文件夹**上传到这个仓库（包括 `.github` 隐藏目录）
   - 网页上传时 `.github` 可能被忽略，建议用 git 命令行：
     ```
     cd webtv-android
     git init
     git add -A
     git commit -m "WebTV launcher"
     git branch -M main
     git remote add origin https://github.com/你的用户名/webtv-launcher.git
     git push -u origin main
     ```
3. 打开仓库页面 → **Actions** 标签 → 等待 `Build WebTV APK` 运行完成（首次约 3–5 分钟）
4. 点进这次运行记录，在最下方 **Artifacts** 里下载 `WebTV-APK`（是个 zip，解压得到 `WebTV-H5Pro.apk`）

> 全程在 GitHub 云端完成，你的 Mac 不需要装 Java、Android SDK 或 Gradle，也不用下载几个 GB 的编译环境。
> 推送代码这一步必须用 git 命令行（网页上传会漏掉 `.github` 隐藏目录，导致 Actions 不触发）。

## 安装到当贝 H5 Pro

三种方式，任选其一：

1. **U 盘（最稳）**：把 `WebTV-H5Pro.apk` 拷到 U 盘插盒子，用当贝桌面里的「文件管理/媒体中心」找到 APK 点击安装。若被拦截，去「设置 → 安全 → 允许安装未知来源应用」打开开关。
2. **局域网传**：电脑上 `python3 -m http.server 8000` 起个临时下载页，盒子浏览器访问 `http://192.168.31.134:8000` 下载安装。
3. **当贝助手**：手机装「当贝助手」，同一 WiFi 下推送 APK 到盒子安装。

## 首次使用

1. 确保电脑上的 WebTV 正在运行（`webtv/start.sh`），盒子连的是同一个 WiFi
2. 打开桌面上的 **WebTV** 图标
3. 应该直接出现网页首页。如果弹出「WebTV 服务器地址」对话框，检查地址是不是
   `http://192.168.31.134:8080/`，不是就改成电脑当前 IP（电脑上执行 `ipconfig getifaddr en0` 可查）

## 改服务器地址

电脑 IP 变了以后：在 WebTV 里按遥控器**菜单键**（或设置键）→ 弹窗里输入新地址 → 连接。
地址会记住，下次直接打开。

## 自定义默认地址

编辑 `app/src/main/java/com/webtv/launcher/MainActivity.java` 顶部的：

```java
private static final String DEFAULT_URL = "http://192.168.31.134:8080/";
```

改完重新推送代码触发 Actions 编译即可。不过一般没必要——盒子上的菜单键就能改。

## 目录结构

```
webtv-android/
├── .github/workflows/build-apk.yml   # 云端编译配置
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/webtv/launcher/MainActivity.java
│       └── res/                      # 图标 / 主题 / 名称
├── build.gradle
├── settings.gradle
├── gradle.properties
└── README.md
```
