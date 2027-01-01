# MinePhone — Minecraft Java 26.3 (Fabric) Multiplayer Smartphone Ecosystem

MinePhone adds an Android-style smartphone ecosystem to Minecraft Java Edition **26.3** (Fabric).
Built with **Java 25**, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Fabric Loom 1.20-SNAPSHOT,
Gradle 9.9.4. Minecraft 26.x ships unobfuscated (Mojang names), so the code uses Mojang mappings.

## Downloads (for players)

| File | Where to get it |
|---|---|
| **MinePhone mod JAR** (compiled, 26.3) | [minephone-1.0.0.jar](https://github.com/Rahulthecoder67/MinePhone/releases/download/v1.0.0/minephone-1.0.0.jar) |
| **Fabric API 0.170.0+26.3** (required dependency) | [Modrinth page](https://modrinth.com/mod/fabric-api/version/0.170.0+26.3) · [direct .jar](https://cdn.modrinth.com/data/P7dR8mSH/versions/uim1dISX/fabric-api-0.170.0%2B26.3.jar) |
| **Fabric Loader 0.20.1** | [Fabric installer](https://fabricmc.net/use/installer/) (pick Minecraft 26.3 + Loader 0.20.1) |

Put both `fabric-api-0.170.0+26.3.jar` and `minephone-1.0.0.jar` into the game's `mods/` folder
(client or server). You need **Java 25** to run Minecraft 26.3.

Fabric API on Maven (for Gradle): `net.fabricmc.fabric-api:fabric-api:0.170.0+26.3`
from `https://maven.fabricmc.net/`.

## What is inside

| Module | Package | Status |
|---|---|---|
| Phone shell / home screen / nav | `client.gui` | Implemented |
| Camera + Gallery | `camera`, `gallery` | Implemented (real Minecraft framebuffer capture) |
| Virtual SIM | `sim` | Implemented (one SIM per player UUID, server-side) |
| DRX Money bank | `banking` | Implemented (server-authoritative, persistent) |
| Marketplace | `economy` | Implemented (inventory-validated, atomic trades) |
| Economy villagers | `villagers` | Implemented (custom entities + custom GUI, stock + demand pricing) |
| MineGram | `social.MineGram` | Implemented (profiles, photo posts, feed, likes, comments, follow) |
| MineTube | `social.MineTube` | Implemented as animated PNG frame clips |
| Flappy Bird | `client.gui.FlappyApp` | Implemented (original graphics + sounds, high score) |
| Contacts / Messages / Calls | `social`, `calls` | Implemented (text, photos, WebRTC-room calling) |
| Networking | `networking` | Implemented (CustomPacketPayload + chunked uploads, server-validated) |
| Storage | `storage` | Implemented (atomic JSON + file store) |
| Commands | `commands` | Implemented (`/rha`, `/sim`) |
| Config | `config` | Implemented (`config/minephone.json`) |

## Honest notes

* **Voice calls** — Minecraft has no voice transport. Calls are real player-to-player invitations
  (ringing, accept/reject, end, call state, HUD banner) and the server hands both players a Jitsi Meet
  WebRTC room (`https://meet.jit.si/minephone-<callid>`, free, no account). No audio flows through
  the Minecraft server; open the room link on any device to talk.
* **MineTube videos** — Minecraft cannot decode MP4/WebM in a GUI. MineTube stores player-recorded
  Minecraft clips as sequences of captured PNG frames (up to 8 frames) played back as an animated
  viewfinder. No YouTube import.
* **Camera** — Captures the real Minecraft framebuffer via `net.minecraft.client.Screenshot` and
  `NativeImage`; the viewfinder is a transparent cutout so the world shows live.
* **Build**: compiled with GitHub Actions (`.github/workflows/build.yml`, JDK 25 + Gradle 9.9.4); the built JAR is on the [v1.0.0 release](https://github.com/Rahulthecoder67/MinePhone/releases/tag/v1.0.0). In-game play has not been tested yet.

## Building

Requires **JDK 25** and **Gradle 9.9.4** (or the included GitHub Actions workflow, which installs both).

```bash
gradle build
# JAR: build/libs/minephone-1.0.0.jar
```

## Install on a server

1. Fabric Loader 0.20.1 for Minecraft 26.3 + Fabric API 0.170.0+26.3.
2. Put `minephone-1.0.0.jar` and Fabric API in `mods/`.
3. Start once; `config/minephone.json` and `world/minephone/` are created.

## Commands

Player: `/sim info`, `/rha balance`, `/rha pay <player> <amount>`.
Operator (GameMaster+): `/rha give`, `/rha set`, `/rha shop <MINER|BUILDER|FARMER|BLACKSMITH>`,
`/rha reload`, `/sim block <player>`, `/sim activate <player>`, `/sim info <player>`.

## Feature & compatibility checklist

- [x] Phone home screen, icons, nav, clock/date, battery, notifications, settings, dark UI
- [x] Camera (live cutout viewfinder + real capture), Gallery (grid, preview, retake, send, delete)
- [x] Virtual SIM (one per UUID, persistent, block/activate, server-authoritative)
- [x] DRX Money bank (open with active SIM, deposit/withdraw emeralds, send/receive, history, HUD)
- [x] Marketplace (list/search/buy/cancel; balance validated; no negative balances; no dupes)
- [x] Economy villagers (MINER, BUILDER, FARMER, BLACKSMITH; custom GUI, stock, demand pricing)
- [x] Flappy Bird (original assets, high score persisted, restart, pause, sounds)
- [x] MineGram and MineTube, Contacts, Messages, Calls
- [x] Multiplayer sync, server-validated packets, chunked uploads, persistent storage
- [x] Admin commands gated by permission level
- [ ] Direct MP4/WebM playback (not possible in MC GUI — frame clips instead)
- [ ] Voice audio carried by the Minecraft server (not possible — external Jitsi room link)

## License

MIT
