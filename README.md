# Donkey Curse — an addon for Iron's Spells 'n Spellbooks 0.2.42 — experimental source

Target: Minecraft 1.21.1 / NeoForge 21.1.228 / Java 21 / Iron's Spells 'n Spellbooks 1.21.1-3.16.4.

## Current features
- Registers the Eldritch spell `donkeycurse:donkey_curse`.
- Targets a player or zombie in the caster's aim up to 48 blocks away.
- Casts a homing visual projectile and transforms the hit target into a vanilla donkey proxy.
- A transforming player is hidden and placed in a fixed camera position above the proxy; mouse look controls the camera.
- Player armor and held items are hidden during the transformation and restored afterward.
- Transformation duration: level I 5 seconds, level II 10 seconds, level III 15 seconds.
- Taking damage on the proxy or original target restores the target.
- Other players can mount and control the proxy donkey.
- The effect expires and restores the target automatically; target death and logout are handled.

## Experimental limitations
This is experimental source, not a fully verified finished mod. The target is not literally replaced with a donkey entity: the original player remains server-side and a separate vanilla donkey is the visible/ridable proxy. Active transformations are held in memory and are not saved across server restarts. Some camera, spectator, passenger, and network edge cases still require LAN testing.

## Build
Use Java 21 and Gradle 8.10+ with network access:
`gradle build`
A successful build should create `build/libs/donkeycurse-0.2.42.jar`.

## LAN test
Install the built JAR on the LAN host and every client. All participants need Minecraft 1.21.1, NeoForge, and Iron's Spells 3.16.4. Obtain/select the registered spell and aim at another player or zombie.

Build dependency note: Iron's Spells and Iron's Lib are resolved from Modrinth Maven using pinned NeoForge versions 1.21.1-3.16.4 and 1.21.1-2.2.0. This provides an alternate repository if code.redspace.io is unreachable from the build machine.
