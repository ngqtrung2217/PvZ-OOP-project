# Plants vs. Zombies — Map Builder & Survival

[English](README.md) · [Tiếng Việt](README.vi.md)

Đồ án môn **Lập trình Hướng đối tượng**: game phòng thủ bàn cờ 5×9 bằng Java/JavaFX, gồm Campaign có kịch bản và chế độ Custom với Map Editor tự thiết kế map.

## Tính năng

- **Campaign:** 3 màn, wave zombie theo JSON, thắng sau wave cuối.
- **Custom:** tự vẽ Cỏ/Nước/Hố, chọn Sun khởi đầu, cây được dùng, số turn hoặc vô hạn; zombie spawn ngẫu nhiên và dồn dập dần.
- **Map Editor:** lưu, mở, chơi thử map; kiểm tra hợp lệ và xem kỷ lục của bố cục.
- **Chiến đấu:** 6 loại cây, 6 loại zombie, giáp, bơi/chết đuối, LilyPad 2 tầng, xe cắt cỏ, xẻng, Sun và cooldown.
- **Điểm & kỷ lục:** top 10 theo từng bố cục; chơi thử không lưu kỷ lục.

## Công nghệ

Java 17+ · JavaFX 21 · Maven · Gson · JUnit 5 · GitHub Actions.

## Chạy

```bash
./mvnw test          # unit test
./mvnw javafx:run    # chạy game
./scripts/package.sh # đóng gói Linux x86_64
```

Dữ liệu người chơi: `~/.pvz/maps/` (map Custom) và `~/.pvz/records.json` (kỷ lục).

## Luật chơi

- **Địa hình:** Cỏ trồng mọi cây trừ LilyPad; Nước cần LilyPad rồi trồng 1 cây lên trên; Hố không trồng được.
- **Spawn:** có `gracePeriod`; mỗi turn dài `turnDuration`, spawn mỗi `interval(n) = max(T_min, T0 × decay^n)` giây; FlagZombie mở đầu turn; loại zombie theo bảng trọng số; giới hạn `maxAliveZombies`. Cấu hình: `spawn_spec.json`.
- **Nước:** mỗi zombie có `drownChance`, tung xúc xắc lúc spawn; không biết bơi thì chết đuối; kiểm tra nước trước va chạm cây.
- **Kết thúc:** Campaign thắng sau wave cuối; Custom thắng khi hết `maxTurns` và sạch sân; map vô hạn không có thắng; thua khi zombie vào nhà.
- **Điểm:** `(kill + thời gian + 100×turn + thưởng thắng) × clamp(150/sun, 0.5, 2.0)`. Kill: Normal/Flag 10, Water 15, Cone 20, Pole 25, Bucket 40; chết đuối tính 50%. Cấu hình: `score_spec.json`.
- **Kỷ lục:** định danh bố cục bằng SHA-256(`tiles + allowedPlants`), lưu top 10.
- **Editor:** chặn lưu khi thiếu tên hoặc chưa chọn cây; cảnh báo nước thiếu LilyPad, thiếu Sunflower/cây tấn công, hàng toàn Hố.

Map Custom lưu JSON gồm `tiles` 5×9, `startingSun`, `allowedPlants`, `maxTurns` (`null` = vô hạn) và `waves` (chỉ Campaign).

## Thiết kế OOP

```text
GameObject → Entity → Plant / Zombie
GameObject → Tile / Projectile
```

- **State:** `GameState` (Menu, Playing, Pause, Victory, GameOver), `ZombieState` (Walking, Eating, Vaulting, Swimming, Drowning, Dead).
- **Strategy:** `SpawnPolicy` (Scripted / EscalatingRandom).
- **Observer:** `CombatEventBus` cho âm thanh, hiệu ứng và tính điểm.
- **Factory:** `PlantFactory`, `ZombieFactory`, `TileFactory`.
- **Builder + Director:** `MapBuilder`, `LevelDirector`.
- **Template Method:** `ShootingPlant`, `ArmoredZombie`, `EndState`, `ParticleEffect`.
- **Dependency Inversion:** `PlantContext`, `SunWallet`, `TerrainQuery`.

Thêm cây/zombie/địa hình chỉ cần subclass, bổ sung spec JSON và đăng ký trong factory tương ứng.

## Cấu trúc

```text
src/main/java/com/pvz/
├── core/       # game loop, chuyển state, input
├── model/      # board, tile, plant, zombie, projectile, wave, economy
├── state/      # các màn hình theo State Pattern
├── system/     # collision, defense, event, score, audio, effect, resource
├── builder/    # map builder, director, validator
├── io/         # JSON, kỷ lục, đường dẫn dữ liệu
└── view/       # renderer JavaFX, HUD, editor, level select
src/main/resources/{assets,data,levels}
src/test/java/com/pvz/
```

## Phân công

| Thành viên | Phụ trách chính |
|---|---|
| **Trung** | `core/`, `model/base/`, `model/board/`, `model/tile/`, `state/game/` |
| **An Nguyên** | `model/plant/`, `model/economy/`, `plants_spec.json` |
| **Ngọc Minh** | `model/zombie/`, `model/wave/`, `zombies_spec.json`, `spawn_spec.json` |
| **Tuấn Minh** | `model/projectile/`, `system/`, `score_spec.json` |
| **Quang** | `builder/`, `io/`, `view/`, `resources/levels/` |

**Git:** nhánh `feat/...`, `fix/...`, `refactor/...`; tạo Pull Request vào `main`.

## Asset

Christmas pixel-art từ **Christmas Village** (MurphysDad, CC0), **Holiday Expansion** (ZomBCool & jhanson9012, CC0), **Gingerbread Man** (AntumDeluge, CC BY 3.0/4.0); sprite còn lại dựng lại từ palette của các pack. Các file `.wav` được tổng hợp trong dự án.
