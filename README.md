# MinePhone — Minecraft Java (Fabric) Multiplayer Smartphone Ecosystem

MinePhone adds an Android-style smartphone ecosystem to Minecraft Java Edition (Fabric): phone UI,
camera + gallery, virtual SIM, DRX Money bank, player marketplace, economy villagers, MineGram,
MineTube, contacts/messages/calls, GPS and Flappy Bird. Built with **Java 25** and Mojang mappings.

## Downloads

| File | Minecraft | Fabric Loader | Fabric API (required) | MinePhone JAR |
|---|---|---|---|---|
| **26.3 build** | 26.3 | 0.20.1 | [0.170.0+26.3](https://cdn.modrinth.com/data/P7dR8mSH/versions/uim1dISX/fabric-api-0.170.0%2B26.3.jar) · [Modrinth](https://modrinth.com/mod/fabric-api/version/0.170.0+26.3) | [minephone-1.1.1.jar](https://github.com/Rahulthecoder67/MinePhone/releases/download/v1.1.1/minephone-1.1.1.jar) |
| **26.1.2 build** | 26.1.2 | 0.19.5 | [0.155.5+26.1.2](https://cdn.modrinth.com/data/P7dR8mSH/versions/eWibLX0f/fabric-api-0.155.5%2B26.1.2.jar) · [Modrinth](https://modrinth.com/mod/fabric-api/version/0.155.5+26.1.2) | [minephone-1.1.1+26.1.2.jar](https://github.com/Rahulthecoder67/MinePhone/releases/download/v1.1.1%2B26.1.2/minephone-1.1.1%2B26.1.2.jar) |

- **Fabric Loader installer:** https://fabricmc.net/use/installer/ (pick Minecraft 26.3 + Loader 0.20.1, or 26.1.2 + Loader 0.19.5)
- **Releases page:** https://github.com/Rahulthecoder67/MinePhone/releases
- **Fabric API on Maven (Gradle):** `net.fabricmc.fabric-api:fabric-api:0.170.0+26.3` (26.3) or `0.155.5+26.1.2` (26.1.2) from `https://maven.fabricmc.net/`.

Put the matching `fabric-api-*.jar` and the matching `minephone-*.jar` into the game's `mods/` folder
(client or server). You need **Java 25** to run Minecraft 26.x. The 26.1.2 JAR is built from the
`26.1.2` git branch; the 26.3 JAR is built from `main`.

### What changed in v1.1.1

* **Fixed startup crash on both 26.1.2 and 26.3.** The camera-zoom mixin hooked the wrong method
  (`getFieldOfViewModifier()` instead of `getFieldOfViewModifier(boolean, float)`), so Mixin threw an
  injection error while the client player loaded — before the world opened. The mixin now targets
  `getFieldOfViewModifier(ZF)F` with the correct parameters.
  **Use 1.1.1 instead of 1.1.0.**

### What changed in v1.1

* **Phone, spawn-egg and mod icon textures** are now real pixel-art PNGs generated at build time
  (previously the item model pointed at an empty/missing texture, which showed as a purple-black glitch).
* **Camera** — drag anywhere in the viewfinder to look around (full 360° yaw, pitch clamped ±89°);
  **− / +** buttons or the mouse wheel zoom 100% / 150% / 200% / 300% / 400% (applied to the player FOV);
  the shutter saves exactly the viewfinder rectangle.
* **Gallery photo viewer** — zoom 1×–4× with buttons (`-`, `+`, `1:1`, `x2`, `Reset`) or scroll,
  drag to pan while zoomed.
* **GPS app** (new, 13th app) — shows X/Y/Z, chunk, biome and dimension; a live compass with
  facing label; buttons to face North/East/South/West; and an online-players tab.

## What is inside

| Module | Package | Status |
|---|---|---|
| Phone shell / home screen / nav | `client.gui` | Implemented |
| Camera + Gallery | `camera`, `gallery` | Implemented (real Minecraft framebuffer capture, 360° look, zoom, zoomable viewer) |
| GPS | `client.gui.GpsApp` | Implemented (coordinates, compass, face-N/E/S/W, online players) |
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
  `NativeImage`; the viewfinder is a transparent cutout so the world shows live. Zoom is a client-side
  FOV mixin (`AbstractClientPlayerMixin`) that only acts while the camera app is open.
* **Build**: compiled with GitHub Actions (`.github/workflows/build.yml`, JDK 25 + Gradle 9.9.4) for
  both 26.3 (`main`) and 26.1.2 (`26.1.2` branch); the built JARs are on the releases page.
  In-game play has not been tested yet.

## Building

Requires **JDK 25** and **Gradle 9.9.4** (or the included GitHub Actions workflow, which installs both).

```bash
gradle build
# JAR: build/libs/minephone-*.jar
```

## Install on a server

1. Fabric Loader 0.20.1 for Minecraft 26.3 (or Loader 0.19.5 for 26.1.2) + matching Fabric API.
2. Put `minephone-*.jar` and the Fabric API jar in `mods/`.
3. Start once; `config/minephone.json` and `world/minephone/` are created.

## Commands

Player: `/sim info`, `/rha balance`, `/rha pay <player> <amount>`.
Operator (GameMaster+): `/rha give`, `/rha set`, `/rha shop <MINER|BUILDER|FARMER|BLACKSMITH>`,
`/rha reload`, `/sim block <player>`, `/sim activate <player>`, `/sim info <player>`.

## Feature & compatibility checklist

- [x] Phone home screen, icons, nav, clock/date, battery, notifications, settings, dark UI
- [x] Real item/egg/icon textures (generated at build time)
- [x] Camera (live cutout viewfinder + real capture + 360° drag look + zoom), Gallery (grid, preview, zoom 1×–4×, pan, retake, send, delete)
- [x] GPS app (coordinates, chunk, biome, dimension, compass, face N/E/S/W, online players)
- [x] Virtual SIM (one per UUID, persistent, block/activate, server-authoritative)
- [x] DRX Money bank (open with active SIM, deposit/withdraw emeralds, send/receive, history, HUD)
- [x] Marketplace (list/search/buy/cancel; balance validated; no negative balances; no dupes)
- [x] Economy villagers (MINER, BUILDER, FARMER, BLACKSMITH; custom GUI, stock, demand pricing)
- [x] Flappy Bird (original assets, high score persisted, restart, pause, sounds)
- [x] MineGram and MineTube, Contacts, Messages, Calls
- [x] Multiplayer sync, server-validated packets, chunked uploads, persistent storage
- [x] Admin commands gated by permission level
- [x] Compiles for Minecraft 26.3 (Loader 0.20.1) and Minecraft 26.1.2 (Loader 0.19.5)
- [ ] Direct MP4/WebM playback (not possible in MC GUI — frame clips instead)
- [ ] Voice audio carried by the Minecraft server (not possible — external Jitsi room link)

## License

MIT
