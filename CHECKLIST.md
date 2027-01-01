# MinePhone 26.3 — Feature & Compatibility Checklist

| Feature | Implemented | Server-authoritative | Persistent | Notes |
|---|---|---|---|---|
| Phone UI (home, icons, nav, clock, battery, notifications, settings) | Yes | - | - | dark modern UI |
| Camera live view + capture | Yes | - | Photos server-side | `Screenshot` + `NativeImage`, cutout viewfinder |
| Gallery grid, preview, retake, send, delete | Yes | Yes | Yes | chunked transfer |
| Virtual SIM | Yes | Yes | Yes | one per UUID, block/activate |
| DRX Money bank | Yes | Yes | Yes | deposit/withdraw emeralds, transfer, history |
| Balance HUD bottom-right | Yes | Yes | Yes | attaches after SUBTITLES HUD layer |
| Marketplace | Yes | Yes | Yes | atomic buy/cancel, inventory validation |
| Economy villagers x4 | Yes | Yes | Yes | custom GUI, stock, demand pricing |
| Flappy Bird | Yes | high score | Yes | original graphics/sounds |
| MineGram | Yes | Yes | Yes | photo posts, likes, comments, follow |
| MineTube | Yes (frame clips) | Yes | Yes | no MP4 playback possible in MC GUI |
| Contacts / Messages / Photos | Yes | Yes | Yes | block option |
| Calls | Yes (signaling + room) | Yes | - | voice via external Jitsi WebRTC room |
| Admin commands /sim /rha | Yes | Yes (GameMaster+) | Yes | |
| Config | Yes | - | Yes | config/minephone.json |

## Compatibility
- Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Java 25, Gradle 9.9.4
- Client + server (single JAR), light on low-end devices
- Online-mode safe; offline-mode only if owner configured it
