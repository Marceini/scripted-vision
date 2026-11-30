# Scripted Vision

[![Modrinth](https://img.shields.io/modrinth/dt/scripted-vision?logo=modrinth&label=Modrinth)](https://modrinth.com/mod/scripted-vision)
[![Build](https://github.com/dem0rg-official/scripted-vision/actions/workflows/build.yml/badge.svg)](https://github.com/dem0rg-official/scripted-vision/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

A NeoForge mod for Minecraft 1.21.1 that gives mapmakers tools for cinematic
storytelling: screen fades, flashes, text prompts and scripted cameras. Every
effect is a command, so it works with command blocks, functions and any other
trigger.

Download: <https://modrinth.com/mod/scripted-vision>

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.235 or newer
- Java 21 (for building)

## Commands

The root command is `/scriptedvision` (alias `/sv`) and needs permission level 2.
A player selector goes right after the root command, before the sub-command.

```
/sv <targets> fade   <in|out> <color> <speed> <duration>
/sv <targets> prompt <speed_in> <duration> <speed_out> <text...>
/sv <targets> flash  <color> <peak_speed> <fade_out_speed>
/sv <targets> camera <x> <y> <z> <yaw> <pitch> <zoom> <zoom_time> <duration> [cinema_bars]
/sv <targets> target_camera <x> <y> <z> <target_mob> <zoom> <zoom_time> <duration> <cinema_bars> <direct|follow>
```

Examples:

```
/sv @p prompt 0.5 1 0.25 Hello world
/sv @a fade in #000000 1.5 3
/sv Steve flash #FF0000 0.1 2
```

## Building

```
./gradlew build
```

The mod jar is written to `build/libs/`. To start a development client:

```
./gradlew runClient
```

## Contributing

Issues and pull requests are welcome. Please open an issue first for larger
changes so the approach can be discussed.

## License

The mod is released under the [MIT License](LICENSE).

The project was started from the NeoForged MDK template, whose own MIT license
is kept in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt). Minecraft's official
mappings are covered by a separate license, see
<https://github.com/NeoForged/NeoForm/blob/main/Mojang.md>.
