<img src="common/src/main/resources/assets/fontbooster/icon.png" width="96" alt="FontBooster 像素风图标">

# FontBooster

[English](README.md)

适用于 Minecraft Java 版 26.4.1 的客户端模组。可提升界面位图字体的清晰度，也支持使用多通道有符号距离场（MSDF）渲染 TrueType 字体。

## 效果对比

以下截图均来自 NeoForge 客户端。打开原图可以看清笔画边缘的差异。

**原版位图字体**　界面尺寸设为 3 时，可以对比“语言设置”中的细横画。上半部分使用原版渲染，下半部分开启了位图字体增强。

![中文和日文位图字体在开启增强前后的效果](docs/images/bitmap.png)

**MiSans 中英文**　左右两侧使用同一个 MiSans 资源包。左侧为原版 TTF，右侧为 MSDF。可以对比“你好世界”的撇捺和英文单词 Adventure 的弧线。

![MiSans 中文与英文的原版 TTF 和 MSDF 渲染对比](docs/images/truetype.png)

**更多字体**　从上到下依次为 Georgia、Consolas、Trebuchet MS 和 Comic Sans MS。每组左右两侧的字号和采样倍率相同，方便比较字母、符号和数字的边缘。

![四款字体在相同条件下的效果，左侧为原版 TTF，右侧为 MSDF](docs/images/typefaces.png)

**Iris 光影兼容性**　左图关闭光影，世界文字使用 MSDF。右图开启 Complementary Unbound 光影，世界文字自动切换到原版 TTF，实体名牌和文本展示实体仍然可见。

![关闭和开启 Iris 光影时，文本展示实体和史莱姆名牌的显示效果](docs/images/iris.png)

## 安装

将对应加载器的一个 JAR 放入客户端的 `mods` 目录，启动游戏即可生效。使用原版中文字体和 3 倍界面尺寸可以观察细笔画的变化。

- Fabric 版需要 Fabric Loader 0.20.1 或更高版本，以及适配 26.4.1 的 Fabric API。
- NeoForge 版使用 NeoForge 26.4.1.1-beta 构建。

## 配置

两个开关相互独立，全部关闭即可恢复原版字体渲染。

- `enabled` 默认开启，用于改善原版中文等高采样率位图字体在界面缩放后的清晰度。`method` 只控制位图增强，目前支持 `SHADER`。
- `ttfMsdf` 默认关闭。开启后，界面和世界内由资源包 `ttf` 提供器提供的字形使用 MSDF 渲染。请先启用包含 TrueType 字体的资源包。仅使用原版位图字体时，此开关没有可见效果。

使用 Iris 光影时，实体名牌、告示牌等世界文字自动使用原版 TTF 渲染，菜单和聊天栏继续使用 MSDF。关闭光影后，世界文字自动恢复 MSDF。

开启 `ttfMsdf` 后，后台线程按需生成 MSDF 字形，渲染线程每帧将已生成的字形上传到字体图集。重载资源后会重新生成字形。

- `showPendingGlyphs` 默认为 `true`。设为 `false` 后，等待生成和上传的字形会留空并保留字宽。字体真正缺字时仍显示原版缺字符号。
- `maxGlyphUploadsPerFrame` 默认为 `0`，每帧上传全部已生成的字形。设为正整数可限制每帧的上传数量，界面和世界中的所有 MSDF 字体共用此上限。较低的上限可分散上传开销，但会延长新字形的等待时间。

- **NeoForge** 在模组列表中选择 FontBooster，打开配置页，修改后点击“完成”即可刷新字体。配置文件为 `config/fontbooster-client.toml`。
- **Fabric** 首次启动后编辑 `config/fontbooster.properties`，保存后按 `F3 + T` 重载资源，或重启游戏。

例如，在 Fabric 上隐藏占位框并限制每帧最多上传 8 个字形时，可使用以下配置。旧配置可直接补上缺少的项。

```properties
enabled=false
method=SHADER
ttfMsdf=true
showPendingGlyphs=false
maxGlyphUploadsPerFrame=8
```

## 开发

使用 JDK 25。在项目根目录运行 `.\gradlew.bat buildRelease`，macOS 和 Linux 使用 `sh gradlew buildRelease`。两个安装包位于 `build/libs/`。

开发客户端可分别用 `:fabric:runClient` 或 `:neoforge:runClient` 任务启动。两端编译同一份 `common/src/main` 下的 Java 代码和着色器，加载器元数据放在各自的子项目中。游戏和依赖版本由 `gradle/libs.versions.toml` 管理。

FontBooster 使用 GPL-3.0-only 许可证，详见 [LICENSE](LICENSE)。两个安装包均内嵌 slmpc 的 `msdfgen-java`（MIT），无需另行安装。
