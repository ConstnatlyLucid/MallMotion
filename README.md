# MallMotion

**Realistic automatic sliding glass doors for Minecraft.**

MallMotion is a NeoForge mod for Minecraft 26.3, designed to bring realistic automatic entrances to malls, airports, hotels, hospitals and other builds.

## Compatibility

- Minecraft 26.3
- NeoForge 26.3.0.x
- Java 25
- Gradle 9.6

## Features

### Automatic sliding doors
- Single, double and four-panel designs.
- Animated opening and closing.
- Silver, black, white and bronze aluminium finishes.
- Clear, light blue, dark and frosted glass.
- Adjustable door width and height.
- Wall-pocket sliding designs.

### Motion detection
- Automatic player and living-mob detection.
- Adjustable sensor range.
- Configurable opening and closing speeds.
- Adjustable closing delay.
- Obstruction detection and closing reversal.

### Control systems
- Wall-mounted control panel.
- Open, Close, Auto and Lock modes.
- Door adjuster.
- Sensor indicator lights.

### Visual and audio details
- Detailed aluminium frames and glass panels.
- Sensor housings and indicator lights.
- Door and control-panel sound effects.

## Testing

The developer has tested the listed features in Minecraft 26.3 with NeoForge, including door animations, sensors, controls, customization, collision and world persistence.

Other Minecraft versions and mod loaders have not been verified.

## Building from source

Requirements:
- JDK 25
- Gradle 9.6 (the included wrapper can download it)

Build on Windows:

```powershell
.\gradlew.bat build
```

Launch the development client:

```powershell
.\gradlew.bat runClient
```

The resulting mod JAR is located in `build/libs/`.

## Asset generation

The asset generator is `tools/gen_assets.py`.

Requirements: Python, Pillow, NumPy and FFmpeg.

## Known limitations

- Door drops are not yet handled correctly when doors are destroyed by explosions.
- Doors do not currently integrate with mob pathfinding.
- Configuration uses the door adjuster rather than a graphical configuration screen.

## Contributing

Bug reports, suggestions and contributions are welcome. Please open an issue before starting substantial changes.

## License

MallMotion is licensed under the MIT License. See [LICENSE](LICENSE).
