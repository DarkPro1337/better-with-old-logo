# Better with Old Logo

[Better Than Adventure!](https://www.betterthanadventure.net/) already provides native Default and Classic title-screen logos. Better with Old Logo extends that existing support with a separate Custom logo mode, an in-game visual editor, and configurable materials, animation, rotation, and shadow settings.

Based on [OldMCLogo](https://github.com/Lukiiy/OldMCLogo) by Lukiiy.

![Title screen with a customized animated block logo](.github/media/title-screen-custom-logo.png)

## Features

- Native settings integration with Default, Classic, and Custom logo modes
- Visual logo layout editor
- Customizable layouts of different widths and heights
- Multiple block materials in one layout
- Searchable visual block picker
- Painting and erasing directly on the editor canvas
- Canvas resizing, zooming, and scrolling
- Undo and redo
- Configurable animation, rotation, and drop shadow
- Optional scrolling menu background
- Support for the currently loaded texture packs
- English and Russian localization

## Requirements

- Better Than Adventure **8.0.1**
- Babric / Fabric Loader **0.18.4-bta.11** or newer
- Java **17** or newer

This build targets the official BTA Babric environment. It does not target vanilla Beta 1.7.3, modern Minecraft Fabric, or Ornithe.

## Installation

1. Install Better Than Adventure 8.0.1 with the official Babric loader.
2. Build `better_with_old_logo-1.3.0+8.0.1.jar` from source. See [Building from source](#building-from-source). This repository currently has no published GitHub release.
3. Place the JAR in the instance `mods` folder.
4. Launch the client.

The mod is client-side only. Dedicated servers do not need it. HalpLibe, Mod Menu, and other extra libraries are not required.

## Settings and logo editor

Open **Options**, then select **Old Logo** in the sidebar.

![Native OldLogo options page](.github/media/options-page-en.png)

The Logo category starts with **Logo Mode**:

- **Default** draws Better Than Adventure's original title-screen logo.
- **Classic** draws Better Than Adventure's original animated block logo.
- **Custom** draws the user-defined block logo from the visual editor.

Default and Classic reuse BTA's own rendering. Custom uses the editor layout, material palette, animation, rotation, inverted-block, and shadow options.

The Logo category also lists animation, animation speed, shadow, inverted blocks, and rotation. Those appearance settings apply to Custom mode. Scroll down to **Edit Logo Layout** to open the visual editor. The Background category controls optional dirt-background scrolling.

Ordinary settings take effect immediately and are written to `config/oldLogo.json` when the Options screen closes.

In the editor:

- Left-click paints with the selected palette material. Right-click erases.
- **Add**, **Replace**, and **Remove** manage palette materials. Adding or replacing a material opens the block picker.
- The width and height fields resize the canvas. Shrinking asks for confirmation if occupied cells would be discarded.
- **-**, **+**, and **Fit** zoom the canvas. The mouse wheel scrolls it.
- **Undo** and **Redo** reverse drawing, palette, and resize operations. Ctrl+Z and Ctrl+Y also work.
- **Done** saves the layout and palette together. **Cancel** or Escape discards unapplied editor changes.

![Visual logo editor](.github/media/logo-editor-en.png)

The block picker lists available blocks with their current textures. Type in the search field to filter by name, identifier, or numeric ID.

![Searchable visual block picker](.github/media/block-picker-en.png)

![Block picker filtered by search](.github/media/block-picker-search-en.png)

## Configuration

The config file is created at `config/oldLogo.json` in the game directory. Manual JSON editing is optional. Existing files that use the original nested JSON format continue to load, including custom layouts and unknown fields. Configurations that do not yet contain `logo.mode` keep their current layout and use Custom mode, matching the previous title-screen behavior. Fresh installations also start in Custom mode.

The layout, material, animation, rotation, inverted-block, and shadow keys apply to Custom mode. Default and Classic continue to use BTA's native logos.

| Key | Default | Meaning |
| --- | --- | --- |
| `logo.mode` | `custom` | `default`, `classic`, or `custom` |
| `logo.lines` | BTA Classic `MINECRAFT` layout | Rows of characters that make up the custom logo |
| `logo.rotation` | `[15, 0, 0]` | Rotation in degrees around X, Y, and Z |
| `logo.shadow` | `true` | Draw the drop shadow pass |
| `logo.animation.enabled` | `true` | Animate the falling and settling blocks |
| `logo.animation.speed` | `1` | Animation speed multiplier |
| `blocks.map` | `{ "*": 1 }` | Character-to-block mapping |
| `blocks.inverted` | `true` | Keep the original block orientation. Set to `false` to rotate blocks 180 degrees on X |
| `scrollingBackground.enabled` | `false` | Scroll the textured menu background |
| `scrollingBackground.speed` | `0.1` | Background scroll speed |
| `scrollingBackground.onlyTitle` | `false` | Restrict background scrolling to the title screen |

Numeric IDs from the original config still work for blocks whose IDs did not change. In BTA 8.0.1, stone remains ID `1`, so the default `"*": 1` mapping is unchanged. BTA remapped many other block IDs. For example, dirt is ID `220` rather than the Beta `3`. Named identifiers such as `"minecraft:stone"`, `"stone"`, or `"tile.dirt"` are also accepted. Invalid, missing, or air identifiers are skipped instead of crashing the title screen.

If `oldLogo.json` cannot be parsed, the unreadable file is copied to `oldLogo.json.invalid` and the mod continues with safe defaults.

### Logo modes and the title-screen Easter egg

Better Than Adventure already includes a Default 2D logo and a Classic animated block logo. Clicking the logo toggles **Alpha Menu**, which switches between those two native logos.

- In **Default** and **Classic** modes, that Easter egg remains fully functional because the mod leaves BTA's logo rendering and click handling in place. The click updates Alpha Menu immediately, and Better with Old Logo writes the matching `logo.mode` so the choice survives a client restart without opening Options.
- In **Custom** mode, the custom logo stays on screen. Clicking the logo still toggles Alpha Menu, which continues to switch the panorama and dirt-background behavior, but it does not replace the custom logo.

Selecting Default or Classic in the Old Logo options also updates Alpha Menu so the chosen native logo appears immediately.

Custom is the default for new installations and for existing configurations that do not yet contain `logo.mode`. While Custom is active, Alpha Menu only controls the panorama or dirt background. While Default or Classic is active, Alpha Menu is the native source of truth for which of those two logos is shown.

### Known limitations

- Optional background scrolling follows BTA's dirt menu texture. The title screen keeps BTA's panorama when that panorama is enabled, so dirt scrolling is visible on menus that use the dirt background. If **Title Screen Only** is enabled while the panorama is showing, the title screen has no dirt texture to scroll.
- Logo blocks use the currently loaded game and texture-pack models. The mod does not bundle Minecraft or BTA assets.

## Building from source

Use Java 21 to run Gradle. The project compiles the mod for Java 17.

```powershell
.\gradlew.bat clean build
```

On Unix-like systems:

```bash
./gradlew clean build
```

The remapped mod JAR and sources JAR are written to `build/libs/`.

## Credits and license

Original OldMCLogo by [Lukiiy](https://github.com/Lukiiy/OldMCLogo).

BTA port, native settings integration, visual editor, and further development by Artem Chernykh.

This project is an independent fork. It is not an official continuation endorsed by the original author.

Licensed under the BSD 3-Clause License. See [LICENSE](LICENSE).
