<p align="center">
  <a href="https://github.com/bzddbz114/InkPad/releases/download/v1.1/InkPad-1.1-demo.mp4"><img src="docs/media/inkpad.gif" width="100%" alt="墨页手写 InkPad · 在键盘上画抛物线、写下 y = x²，问 ChatGPT 斜率怎么算"></a>
</p>

<p align="center">
  <strong>在 Claude 和 ChatGPT 安卓应用里写公式、画草图，把笔迹作为图片提问。</strong><br>
  支持手指和触控笔，无需先存到相册。
</p>

<p align="center">
  <a href="https://github.com/bzddbz114/InkPad/releases/download/v1.2/InkPad-1.2.apk"><img src="docs/media/download.svg" width="42%" alt="下载 APK v1.2"></a>
  &nbsp;
  <a href="https://github.com/bzddbz114/InkPad/releases/download/v1.1/InkPad-1.1-demo.mp4"><img src="docs/media/demo.png" width="42%" alt="下载 15 秒宣传片 MP4，含配乐"></a>
</p>

<p align="center">
  <a href="#快速上手">快速上手</a> ·
  <a href="#添加图片">添加图片</a> ·
  <a href="#隐私与草稿">隐私与草稿</a> ·
  <a href="#开发与测试">开发与测试</a> ·
  <a href="https://github.com/bzddbz114/InkPad/releases/tag/v1.2">发布说明</a>
</p>

## 快速上手

墨页是一款为 **Android 10 及以上平板**开发的非官方输入法，适配 [Claude](https://play.google.com/store/apps/details?id=com.anthropic.claude) 和 [ChatGPT](https://play.google.com/store/apps/details?id=com.openai.chatgpt)。墨页把笔迹转成 PNG，由接收图片的应用识别。

> **从 v1.1 升级**　双端版使用独立包名 `ink.pad.dual` 和新签名，可与旧版并存。请单独启用并选中「墨页手写双端版」。原版宣传片演示的是 v1.1 的 ChatGPT 界面。

1. **安装并试写**　下载 [InkPad-1.2.apk](https://github.com/bzddbz114/InkPad/releases/download/v1.2/InkPad-1.2.apk)，打开「墨页手写双端版」。先在试写区画一笔，暂时不启用键盘也能复制或分享图片。
2. **启用并切换**　点「1 启用键盘」，在系统输入法列表中开启墨页。回到应用，点「2 切换键盘」并选中它。
3. **写下问题**　点「打开 Claude」或「打开 ChatGPT」，进入对话并点输入框。写好后添加图片，确认预览和目标对话，再点发送。用完点「换键盘」切回原来的输入法。

<details>
<summary><strong>查看设置页和试写区</strong></summary>

![墨页设置页的启用、切换、打开 Claude 或 ChatGPT 的按钮和独立试写区](docs/media/setup.png)

如果系统没有自动跳转，在设置中搜索「管理输入法」。连接实体键盘时，检查系统是否允许同时显示屏幕键盘。

</details>

![模拟 Claude 输入框声明支持 PNG 时的键盘界面](docs/media/claude.png)

### 试试这道题

画出一条抛物线，写上 **y = x²**，标出点 **(2, 4)**。添加图片后，可以这样问。

> 能在这张图上解释一下，为什么这个点的切线斜率是 4 吗？

想核对自己的解法？把推导也写上，点「检查步骤」。它和「解题」「转成文字」都只会填入提示词，图片需要另行添加。

## 添加图片

想留在当前对话，优先用「插入图片」。键盘会根据输入框支持的功能调整按钮，部分选项在「更多」里。

| 你看到的按钮 | 怎么用 |
| --- | --- |
| **插入图片** | 点一下，检查输入框中是否出现缩略图。只有输入框声明支持 PNG 时才会显示此按钮。 |
| **复制图片** | 长按输入框，选择粘贴。若只出现文件地址，请删除地址，改用「文件选图」。 |
| **文件选图** | 点按钮生成临时图片，再从当前对话进入系统文件选择器，打开左上角菜单，选「墨页手写双端版」→「本次手写.png」。 |
| **分享给 Claude / ChatGPT** | 键盘自动选择当前应用。独立试写区可手动切换分享目标。系统分享可能打开新对话，原对话中的提示词不会一起转移。 |

<details>
<summary><strong>画布太小、手掌误触，或找不到刚画的图片？</strong></summary>

- 点「展开」放大画布。工具栏显示不全时，可以横向滑动。
- 开启「仅用笔」能忽略手指触摸。如果触控笔也写不了，请关闭它。
- 橡皮会擦掉整条笔画。「清空」后可以撤销。
- 系统文件选择器只列出最近一次点「文件选图」生成的图片。请先添加这一张，再准备下一张。普通相册里看不到这张临时图片。

</details>

## 隐私与草稿

**键盘不联网，不读取对话正文，也不会在停笔时自动发送。** 它检查目标应用、输入框类型和支持的图片格式。请只启用你信任的输入法。

- **草稿**　Claude 键盘、ChatGPT 键盘和独立试写区各有一份内存草稿。切换对话可能保留上次的画布，写下一张前请先清空。系统回收进程后草稿会丢失。
- **临时图片**　保存在私有缓存中，最多可读取 24 小时，系统也可能提前清理。只有主动点「更多」→「存到相册」才会写入相册。
- **复制和分享**　复制会替换系统剪贴板内容，能访问剪贴板的应用也可能读取它。交给客户端或另存到相册的副本由相应应用管理。

## 开发与测试

v1.2 通过了 **17 项 Robolectric 测试**，使用 Android 14 模拟环境。宣传片为界面演示，尚未在小米平板和真实 Claude、ChatGPT 输入框中验证。插图、粘贴和分享取决于接收端支持。

<details>
<summary><strong>从源码构建、签名并运行测试</strong></summary>

在 macOS 或 Linux 上准备 JDK 17、Android SDK Platform 36、Build Tools 36.0.0、zip 和 openssl。设置 `ANDROID_HOME`、`JAVA_HOME`，将 JDK 的 `bin` 目录加入 `PATH`。

```sh
git clone https://github.com/bzddbz114/InkPad.git
cd InkPad
./build.sh
./test.sh
```

- 构建产物为 `InkPad.apk`。首次构建会生成 `local.p12` 和 `local.p12.pass`，请妥善保管。也可通过 `INK_KEY` 和 `INK_PASS` 指定已有密钥和口令。
- 自行签名的 APK 无法直接覆盖签名不同的发布版。安装前请先保存需要的草稿。
- 测试另需 Maven、curl、unzip，首次运行需要联网下载依赖。测试覆盖笔迹绘制、PNG 导出、输入框匹配、图片传递、缓存过期和界面布局。

</details>

[安装包 SHA-256](https://github.com/bzddbz114/InkPad/releases/download/v1.2/SHA256SUMS) · [Android 图片键盘接口](https://developer.android.com/develop/ui/views/touch-and-input/image-keyboard) · [ChatGPT 图片输入说明](https://help.openai.com/en/articles/8400551-chatgpt-image-inputs-faq) · [反馈问题](https://github.com/bzddbz114/InkPad/issues)
