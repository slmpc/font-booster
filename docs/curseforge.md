# FontBooster

## Summary

Sharpen scaled bitmap text in Minecraft menus and chat, or smooth TrueType fonts from resource packs with optional MSDF rendering.

## Description

FontBooster improves text rendering on the Minecraft Java Edition client. You can use its two font settings independently.

**For the default font**

Try GUI Scale 3 and open the language menu. Look at the thin strokes in Chinese or Japanese characters. FontBooster sharpens the edges of high-resolution bitmap glyphs when the game scales them to fit the interface. This setting is on by default. The difference depends on the font and GUI scale.

**For TrueType resource packs**

Enable a resource pack that provides TrueType fonts, then turn on “Use MSDF for TTF fonts”. FontBooster uses multi-channel signed distance fields (MSDF) to smooth curves and diagonals in menus, chat, signs and name tags. The gallery compares MiSans, Georgia, Consolas, Trebuchet MS, and Comic Sans MS. Each pair shows the same text with MSDF off and on. Fonts and resource packs are supplied separately.

New characters are generated in the background. You can hide temporary boxes while they load or limit how many ready glyphs are uploaded per frame. A limit of 0 uploads all ready glyphs.

**Using Iris shaders**

When a shader pack is active, signs and name tags switch to vanilla TrueType rendering to stay visible. Menus and chat keep MSDF. Turn shaders off to restore MSDF in the world automatically.

**Installation**

Install one file for Minecraft Java Edition 26.4.1 in your client's mods folder. Servers need no changes.

- Fabric requires Fabric Loader 0.20.1 or newer and Fabric API for 26.4.1. After the first launch, edit `config/fontbooster.properties`. Set `ttfMsdf=true` to enable MSDF, then press F3 + T or restart.
- NeoForge requires 26.4.1.1-beta or newer for this Minecraft version. Open Mods → FontBooster → Config, change the settings and click Done.
