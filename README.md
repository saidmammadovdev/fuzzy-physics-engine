# Fuzzy Physics Engine

**English** · [Azərbaycanca](README.az.md)

[![Build](https://github.com/saidmammadovdev/fuzzy-physics-engine/actions/workflows/build.yml/badge.svg)](https://github.com/saidmammadovdev/fuzzy-physics-engine/actions/workflows/build.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Paper 1.21.x](https://img.shields.io/badge/Paper-1.21.x-blue)
[![License: MIT](https://img.shields.io/badge/License-MIT-green)](LICENSE)

A Paper plugin that spends server time where players are looking. Every entity gets an attention score `w` between 0 and 1
based on its distance to the nearest player, and that score decides how much physics it receives.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/scaling-dark.svg">
  <img alt="Line chart: with 4,000 distant zombies the tick takes 19.0 ms with the plugin off and 2.4 ms with it on" src="docs/scaling-light.svg" width="100%">
</picture>

## Inspired by Lotfi Zadeh

This project is inspired by the fuzzy logic theory of the renowned Azerbaijani scientist **Lotfi A. Zadeh** (1921–2017),
who introduced fuzzy sets in 1965. In classical logic a statement is either true or false. Zadeh let membership be a matter of
degree, anywhere from 0 to 1.

A Minecraft server is classical in the same sense: an entity is either ticked or it isn't. Here, "this entity matters right now"
is a fuzzy statement, and `w` is its degree of membership.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/attention-dark.svg">
  <img alt="Attention score by distance: 1.0 up to 32 blocks, falling smoothly from 0.9 to 0.2 until 80 blocks, then 0" src="docs/attention-light.svg" width="100%">
</picture>

## How it works

```mermaid
flowchart LR
  E["Entity"] --> D["Distance to<br/>nearest player"] --> W{"w"}
  W -->|"w = 1.0"| S["<b>Sharp</b><br/>full vanilla physics,<br/>every tick"]
  W -->|"0.2 – 0.9"| F["<b>Fuzzy</b><br/>projectile path is<br/>predicted"]
  W -->|"w = 0.0"| Z["<b>Dormant</b><br/>removed from<br/>the tick list"]
  F --> C["one collision sweep<br/>over the path"] --> S
  Z -->|"player approaches"| S
```

| Module | What it does |
|---|---|
| `attention/` | Turns distance into `w` |
| `inertia/` | Fuzzy zone: a projectile is fully simulated once every `max(1, round((1 - w) * 10))` ticks and predicted in between. A ray sweep keeps it from passing through walls or mobs. Dormant zone: ticking stops, while item age and mob despawning are still accounted for |
| `catchup/` | When a chunk unloads, its time and active blocks are saved. When it loads again, furnaces, crops, eggs and animal ages are computed from the elapsed time in one formula |
| `metrics/` | Tick time, skipped ticks and savings, measured by switching the engine off and on |

**No duplication:** each saved timestamp is sealed on unload and consumed before anything is produced, so the same time span is
never paid out twice.

## Benchmarks

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/loads-dark.svg">
  <img alt="Bar chart of tick time with the plugin off and on for zombies, items and flying arrows" src="docs/loads-light.svg" width="100%">
</picture>

| Zombies spawned (100 blocks away) | Off, median ms | On, median ms | Reduction |
|---:|---:|---:|---:|
| 500 | 2.83 | 0.94 | 67% |
| 1,000 | 5.43 | 1.40 | 74% |
| 2,000 | 9.52 | 1.61 | 83% |
| 4,000 | 19.01 | 2.43 | 87% |

Measured on Paper 1.21.11, a flat world, one player and a development PC. These are synthetic loads made of distant entities, the
case the plugin is built for. Entities close to players get full physics and save nothing. Expect different numbers on your server;
`/fuzzy benchmark` measures them.

**Accuracy:** in a side-by-side test, predicted arrows landed within 0.15 blocks of vanilla ones.

## Install

```bash
git clone https://github.com/saidmammadovdev/fuzzy-physics-engine.git
cd fuzzy-physics-engine
./gradlew build
```

Copy `build/libs/FuzzyPhysicsEngine-1.0.0.jar` into your server's `plugins/` folder. Java 21 is required.

| Command | Permission | |
|---|---|---|
| `/fuzzy stats` | `fuzzy.stats` | Entities per zone, tick time, latest catch-up |
| `/fuzzy benchmark [seconds]` | `fuzzy.admin` | Compares tick time with the engine on and off |
| `/fuzzy stress <arrows\|items\|mobs\|clear> [count] [distance]` | `fuzzy.admin` | Creates a test load |
| `/fuzzy reload` | `fuzzy.admin` | Reloads the config |

Zone radii, the offline time limit and each module's on/off switch are in [`config.yml`](src/main/resources/config.yml).
In-game messages and code comments are in Azerbaijani.

## Good to know

- Tested on Paper 1.21.11. Other 1.21.x versions should work but have not been tested. Folia is not supported.
- Mob farms more than 80 blocks from every player stop, even in loaded chunks. To keep them running, set `modules.dormancy: false`.
- Paper has no API to stop a single entity from ticking, so the plugin reaches into a server internal. If that is missing in
  a version, zones are disabled and catch-up keeps working.
- Ender pearls, fireballs, fireworks and Loyalty tridents are never predicted.
- Catch-up does not fire events such as `FurnaceSmeltEvent`, and furnace output only goes to containers in the same chunk.

## Contributing

Issues and pull requests are welcome. Run `./gradlew build` before opening one; it also runs the tests.
The charts are generated by [`docs/generate_charts.py`](docs/generate_charts.py).

## License

[MIT](LICENSE)

## Reference

L. A. Zadeh, "Fuzzy sets", *Information and Control*, 8(3), 338–353, 1965.
