# Donkey Curse 0.2.1 — experimental source

Target: Minecraft 1.21.1 / NeoForge 21.1.228 / Java 21 / Iron's Spells 'n Spellbooks 1.21.1-3.16.4.

## Implemented prototype logic
- Registers `donkeycurse:donkey_curse`.
- Targets another player in a forward 16-block cone.
- Spawns a vanilla AI donkey at the target.
- Hides the original player entity and follows the donkey's position, so the target camera should follow the proxy.
- Vanilla donkey saddle and passenger behavior is used.
- Duration: level I 30 seconds, II 45 seconds, III 60 seconds.
- Expiration, target death and logout attempt cleanup.

## Known prototype limitations
This is experimental source, not a verified finished mod. The player is not literally replaced with an EntityDonkey: the real player remains intact and a separate vanilla donkey is the visible/ridable body. Camera tracking by teleporting the invisible player each tick, passenger interactions, and restoration need LAN testing. Active transformations are held in memory and are not saved across server restarts. Spell scroll/loot acquisition is not implemented; this is only registry integration.
No JAR is included because Gradle is unavailable in this environment and external Maven/Gradle downloads cannot be reached, so compilation was not possible.

## Build
Use Java 21 and Gradle 8.10+ with network access:
`gradle build`
A successful build should create `build/libs/donkeycurse-0.2.1.jar`.

## LAN test
Install the built JAR on the LAN host and every client. All participants need Minecraft 1.21.1, NeoForge, and Iron's Spells 3.16.4. Obtain/select the registered spell and aim at another player within 16 blocks.

Please send the first Gradle compiler error or first in-game issue verbatim.


Build dependency note: Iron's Spells and Iron's Lib are resolved from Modrinth Maven using pinned NeoForge versions 1.21.1-3.16.4 and 1.21.1-2.2.0. This provides an alternate repository if code.redspace.io is unreachable from the build machine.
