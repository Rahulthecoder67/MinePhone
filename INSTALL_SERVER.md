# Server Installation Guide (Minecraft 26.3)

1. Install Minecraft Java 26.3 + Fabric Loader 0.20.1 (server launcher) and Java 25.
2. Put Fabric API `0.170.0+26.3` in `mods/`.
3. Build the mod or download the JAR from the GitHub Actions artifact, then copy
   `minephone-1.0.0.jar` into `mods/`.
4. Start the server once. Files created:
   - `config/minephone.json` — settings
   - `world/minephone/data.json` — SIMs, bank, market, shops, posts, clips metadata, messages
   - `world/minephone/photos/*.img`, `world/minephone/clips/*.img`
5. Give operators permission level 2 (GameMaster) for `/rha give|set|shop|reload` and `/sim block|activate`.
