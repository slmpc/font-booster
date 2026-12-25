<img src="common/src/main/resources/assets/fontbooster/icon.png" width="96" alt="FontBooster pixel art logo">

# FontBooster

**Minecraft Java Edition 26.4.1** · Client only · Fabric and NeoForge · [简体中文](README.zh-CN.md)

FontBooster sharpens scaled bitmap text in menus and chat. If your resource pack uses TrueType fonts, you can also smooth their edges with multi-channel signed distance fields (MSDF).

## See the difference

**Default bitmap fonts.** At GUI Scale 3, look at the horizontal strokes in the Chinese menu labels. The filter is on by default. Results vary with the font and scale, and some sizes look identical.

![The same Chinese and Japanese text in Minecraft with bitmap filtering off and on at GUI Scale 3](docs/images/bitmap.png)

**TrueType resource packs.** Compare the curved edges of “Adventure” and the diagonal strokes below it. Both sides use the same MiSans resource pack. Bring your own pack with a `ttf` provider and enable `ttfMsdf` to try it. FontBooster does not bundle a font.

![MiSans rendered with vanilla TTF on the left and FontBooster MSDF on the right](docs/images/truetype.png)

**More typefaces.** Compare the serifs on the capital I, the curves in the ampersand and the diagonal in 2. Each pair uses the same text, font size and oversampling setting.

![Georgia, Consolas, Trebuchet MS, Comic Sans MS in vanilla TTF and MSDF](docs/images/typefaces.png)

**Iris shaders.** With a shader pack active, world text such as signs and name tags automatically uses vanilla TTF so it stays visible. Menus and chat keep MSDF. Turning shaders off restores MSDF in the world.

![In-game text display and entity name tag with shaders off and with Complementary Unbound enabled](docs/images/iris.png)

The examples were captured in Minecraft on NeoForge. Open the images at full size to inspect the edges. The close-ups use nearest-neighbor enlargement.

## Install

Put **one** matching JAR in your client's `mods` folder. No server installation is required.

| Loader | Requirements for Minecraft 26.4.1 | Change settings |
| --- | --- | --- |
| Fabric | Fabric Loader 0.20.1 or newer and Fabric API | After the first launch, edit `config/fontbooster.properties`. Press **F3 + T** to reload resources or restart the game. |
| NeoForge | NeoForge 26.4.1.1-beta or newer for this Minecraft version | Open **Mods → FontBooster → Config** and click **Done** to apply. The file is `config/fontbooster-client.toml`. |

## Settings

The bitmap filter and TrueType renderer work independently. Set both `enabled` and `ttfMsdf` to `false` to restore vanilla rendering.

| Option | Default | Effect |
| --- | --- | --- |
| `enabled` | `true` | Sharpens scaled, high-resolution bitmap glyphs in the GUI. |
| `method` | `SHADER` | Selects the bitmap filter. `SHADER` is the only available method. |
| `ttfMsdf` | `false` | Enables MSDF for TrueType fonts supplied by resource packs. Bitmap-only packs are unaffected. |
| `showPendingGlyphs` | `true` | Shows a temporary box while an MSDF glyph is being prepared. Turn it off to leave a gap of the same width. Missing characters still show the game's missing glyph. |
| `maxGlyphUploadsPerFrame` | `0` | Limits uploads across all MSDF fonts. Zero uploads every ready glyph. A lower positive limit spreads work over more frames and may delay new characters. |

FontBooster generates MSDF glyphs in the background as characters appear. Reloading resources clears the glyph cache. To try both renderers on Fabric with temporary boxes hidden and up to eight uploads per frame, use these settings in `config/fontbooster.properties`.

```properties
enabled=true
method=SHADER
ttfMsdf=true
showPendingGlyphs=false
maxGlyphUploadsPerFrame=8
```

## Build from source

Use JDK 25. Run `.\gradlew.bat buildRelease` on Windows or `sh gradlew buildRelease` on macOS and Linux. Both installable JARs are written to `build/libs/`.

Use the Gradle tasks `:fabric:runClient` and `:neoforge:runClient` to launch a development client. Both loaders compile the shared Java and shader sources in `common/src/main`. Dependency versions live in [gradle/libs.versions.toml](gradle/libs.versions.toml).

## License

FontBooster is licensed under [GPL-3.0-only](LICENSE). Both JARs include slmpc's `msdfgen-java` (MIT).
