# Multiplayer Setup Guide (26.3)

* Host a Fabric 26.3 server with Fabric API + MinePhone using Java 25.
* Every player installs the same MinePhone JAR client-side (UI is client-side, logic is server-side).
* Online-mode servers: authentication is the server's; MinePhone never bypasses it.
* Offline-mode servers: only when the owner legitimately sets `online-mode=false`.
* Multiplayer: shared marketplace, bank transfers, SIM registry, messages, photo sharing, MineGram,
  MineTube clips, villager shops (shared demand/stock), call invitations.
* Voice calls: both players open the Jitsi Meet room link shown on the call screen.
