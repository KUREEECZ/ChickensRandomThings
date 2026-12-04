# Chickens Random Things

A collection of small Minecraft additions as ideas come up. Built for **Minecraft 1.21.1**, **NeoForge 21.1.268**, and **Java 21**. Install the mod on both the client and server.

## Window blocks

All six blocks are in the **Chickens Random Things** creative tab.

| Block | Without redstone power | With redstone power |
| --- | --- | --- |
| Sky Block | Sky block texture | Live sky window |
| Inverted Sky Block | Live sky window | Inverted sky block texture |
| Void Block | Void block texture | End portal effect |
| Inverted Void Block | End portal effect | Inverted void block texture |
| Ocean Block | Ocean block texture | Procedural ocean window |
| Inverted Ocean Block | Procedural ocean window | Inverted ocean block texture |

The effect covers every exposed face. Matching active windows join seamlessly, including normal/inverted pairs. They retain full block collision and can be mined with a pickaxe, preserving their variant. The void effect is decorative and does not teleport entities.

Sky windows display the current dimension's rendered sky, including its sun, moon, stars, time/weather tint, and clouds when enabled. Clouds follow the client's Off/Fast/Fancy setting and work with Fabulous graphics. The windows hide terrain behind them: the sky is captured before terrain and entities, then Minecraft's cloud renderer draws into the capture. They do not contain a separate world or a custom skybox. One shared sky image and cloud pass are used per frame while sky windows are visible. The first visible frame warms up the capture. Each variant uses its supplied texture on all six faces when inactive and on its inventory item. The original artwork is in `textures/`; Minecraft-ready copies are in `src/main/resources/assets/chickensrandomthings/textures/block/`.

Ocean windows show their own cloudless daylight environment: an infinite ocean viewed from about 1.15 metres above the surface, irregular animated waves, an enlarged sun with soft glare, sunlight reflecting on the water, and haze at the horizon. Nearby waves have procedural surface height and movement parallax, with crest colour and facet lighting that keep the surface readable when looking down. The wave pattern stays anchored as the camera moves. This is a bounded shader height-field effect, with no water physics simulation; distant detail is filtered and displacement fades before the horizon. Adjacent windows share the same horizon and animation. View rays come from the current camera projection, including head bob and FOV, so individual block faces do not warp the view at an angle. It needs no HDRI or ocean image asset; `OceanReference.jpg` is a visual reference and is not included in the jar. The ocean blocks use their supplied textures on all six faces when inactive and on their inventory items.

Ocean quality follows Minecraft's **Graphics** setting: **Fast** uses the original value noise, while **Fancy** and **Fabulous** use 2D simplex noise to reduce square-shaped wave highlights. Changes take effect immediately without restarting or reloading resources. Both shaders share the same lighting, camera and animation code; each compiles only its own noise function. The simplex implementation is adapted from Ashima Arts and Stefan Gustavson's `webgl-noise`, with its MIT notice in `META-INF/licenses/webgl-noise-MIT.txt` inside the jar.

### Crafting

All three base recipes produce **4 blocks**:

```text
M R M
R M R
M R M
```

- **Sky Block:** `M` = lapis lazuli; `R` = redstone dust.
- **Void Block:** `M` = obsidian; `R` = redstone dust.
- **Ocean Block:** `M` = prismarine shards; `R` = redstone dust.

Craft a single block by itself to convert it to its inverted variant. Craft the inverted variant by itself to convert it back, one for one. Recipes unlock in the recipe book when the relevant material or opposite variant is obtained.

## Development

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

The distributable is `build/libs/chickensrandomthings-1.0.0.jar`. GameTests live in `src/gameTest` and are excluded from that jar. They cover power from all six sides, placement beside existing power, recipes, collision, drops, and internal-face culling. `build` compiles the tests; `runGameTestServer` executes them in `run/gametest`.

In VS Code, select **Client** in **Run and Debug** and press **F5** or the Run button. Each launch first compiles the mod and prepares its Minecraft arguments through a Gradle task. The debugger loads classes and resources from `build/`, so it works without VS Code's `bin/` output folders. `gradle/vscode.gradle` reapplies this configuration after IDE imports; `.vscode/launch.json` and `.vscode/tasks.json` are shared project files.

For a repeatable graphics check:

```powershell
.\gradlew.bat runClient -PwindowSmoke
```

This runs the GameTests, copies their generated world into a separate `run/client-smoke` directory, and launches a display wall. It captures daytime, nighttime with power switched, and a resource reload to `run/client-smoke/screenshots`, then closes automatically. It does not modify normal development saves.

Use `.\gradlew.bat runClient -PcloudSmoke` for the cloud-specific scene just below cloud height. It captures Fancy, Off, Fast, Fabulous, and a resource reload in the same screenshot directory, then closes automatically.

Use `.\gradlew.bat runClient -PoceanSmoke` for the procedural ocean preview. It captures a close view at two times, a wall joining normal and inverted ocean windows, the inactive casings, resource reloads, all three graphics modes, both oblique viewing angles, side-to-side walking with head bob enabled, and steep top views of a floor of ocean blocks, then closes automatically. It checks that water pixels animate, that the rendered horizon matches the camera projection during movement, and that live graphics-mode changes and reloads select the appropriate shader. Screenshots are saved to the same directory.

Use `.\gradlew.bat runClient -PoceanNoiseBenchmark` to compare the shipping Fast (value noise) and Fancy/Fabulous (2D simplex noise) shaders, both using analytic derivatives. It renders the complete ocean shader with identical time, camera and wave settings, using paired GPU timestamps and alternating draw order after warmup. The cases cover full-screen horizon, reflection and downward views, plus a 256×256 window. It also checks the shipping surface-intersection function against 262,144 analytically known flat-surface hits to catch search-probe discontinuities. GPU details, median/p95 draw times and comparison images go to `build/reports/ocean-noise/`. These are isolated shader draw measurements, not whole-game FPS measurements; results depend on the GPU and driver. The benchmark lives only in `src/gameTest` and is excluded from the release jar.

After any graphics smoke test or benchmark, run `.\gradlew.bat prepareClientRun` without its optional property to restore normal client launch arguments.

## Ideas for later

- Additional window blocks using custom skybox assets, once those files are available.
- Metal signs with two widely spaced legs.
- Floating signs with a futuristic appearance and ordinary sign editing behavior.

The signs can start with models defined in code or JSON; externally supplied models are optional. Final dimensions, materials, recipes, and artwork can be chosen when implementing them.
