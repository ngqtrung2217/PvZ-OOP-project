# Plants vs. Zombies — Map Builder & Survival

[English](README.md) · [Tiếng Việt](README.vi.md)

**Object-Oriented Programming course project**: a 5×9 lane-defense game built with Java/JavaFX, featuring scripted Campaign levels and a Custom mode with a Map Editor.

## Features

- **Campaign:** 3 levels with JSON-scripted zombie waves; win after the final wave.
- **Custom:** paint Grass/Water/Crater tiles, choose starting Sun, available plants, a turn limit or endless mode; zombies spawn randomly and escalate over time.
- **Map Editor:** save, load, and play-test maps; validate settings and view the layout's records.
- **Combat:** 6 plants, 6 zombies, armor, swimming/drowning, two-layer LilyPads, lawn mowers, shovel, Sun economy, and seed cooldowns.
- **Score & records:** top 10 per layout; play-tests are not saved.

## Tech stack

Java 17+ · JavaFX 21 · Maven · Gson · JUnit 5 · GitHub Actions.

## Run

```bash
./mvnw test          # unit tests
./mvnw javafx:run    # run the game
./scripts/package.sh # package for Linux x86_64
```

Player data lives in `~/.pvz/maps/` (custom maps) and `~/.pvz/records.json` (records).

## Rules

- **Terrain:** Grass takes any plant except LilyPad; Water requires a LilyPad first, then one plant on top; Crater takes nothing.
- **Spawning:** a `gracePeriod` starts the match; each turn lasts `turnDuration`, spawning every `interval(n) = max(T_min, T0 × decay^n)` seconds; a FlagZombie leads each turn; zombie types follow per-turn weight tables; `maxAliveZombies` caps the board. Config: `spawn_spec.json`.
- **Water:** every zombie has a `drownChance`, rolled once at spawn; non-swimmers drown; the water check runs before plant collisions.
- **End conditions:** Campaign is won after the final wave; Custom is won after `maxTurns` and clearing the lawn; endless maps cannot be won; a zombie reaching the house loses.
- **Scoring:** `(kill + time + 100×turns + win bonus) × clamp(150/sun, 0.5, 2.0)`. Kills: Normal/Flag 10, Water 15, Cone 20, Pole 25, Bucket 40; drowned zombies score 50%. Config: `score_spec.json`.
- **Records:** a layout is identified by SHA-256(`tiles + allowedPlants`); the top 10 are kept.
- **Editor:** saving is blocked without a name or plants; warnings cover water without LilyPad, missing Sunflower/attacker, and an all-Crater row.

Custom map JSON: `tiles` (5×9), `startingSun`, `allowedPlants`, `maxTurns` (`null` = endless), and `waves` (Campaign only).

## OOP design

```text
GameObject → Entity → Plant / Zombie
GameObject → Tile / Projectile
```

- **State:** `GameState` (Menu, Playing, Pause, Victory, GameOver), `ZombieState` (Walking, Eating, Vaulting, Swimming, Drowning, Dead).
- **Strategy:** `SpawnPolicy` (Scripted / EscalatingRandom).
- **Observer:** `CombatEventBus` drives audio, effects, and scoring.
- **Factory:** `PlantFactory`, `ZombieFactory`, `TileFactory`.
- **Builder + Director:** `MapBuilder`, `LevelDirector`.
- **Template Method:** `ShootingPlant`, `ArmoredZombie`, `EndState`, `ParticleEffect`.
- **Dependency Inversion:** `PlantContext`, `SunWallet`, `TerrainQuery`.

Adding a plant, zombie, or terrain type only needs a subclass, a JSON spec entry, and a factory registration.

## Structure

```text
src/main/java/com/pvz/
├── core/       # game loop, state transitions, input
├── model/      # board, tile, plant, zombie, projectile, wave, economy
├── state/      # screens implemented with the State pattern
├── system/     # collision, defense, events, score, audio, effects, resources
├── builder/    # map builder, director, validator
├── io/         # JSON, records, user data paths
└── view/       # JavaFX renderers, HUD, editor, level select
src/main/resources/{assets,data,levels}
src/test/java/com/pvz/
```

## Team

| Member | Primary areas |
|---|---|
| **Trung** | `core/`, `model/base/`, `model/board/`, `model/tile/`, `state/game/` |
| **An Nguyên** | `model/plant/`, `model/economy/`, `plants_spec.json` |
| **Ngọc Minh** | `model/zombie/`, `model/wave/`, `zombies_spec.json`, `spawn_spec.json` |
| **Tuấn Minh** | `model/projectile/`, `system/`, `score_spec.json` |
| **Quang** | `builder/`, `io/`, `view/`, `resources/levels/` |

**Git:** use `feat/...`, `fix/...`, `refactor/...` branches and open a Pull Request into `main`.

## Assets

Christmas pixel-art from **Christmas Village** (MurphysDad, CC0), **Holiday Expansion** (ZomBCool & jhanson9012, CC0), and **Gingerbread Man** (AntumDeluge, CC BY 3.0/4.0); remaining sprites were rebuilt from those palettes. All `.wav` files are synthesized in this project.
