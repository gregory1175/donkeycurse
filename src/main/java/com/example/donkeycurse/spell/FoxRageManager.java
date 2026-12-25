package com.example.donkeycurse.spell;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = "donkeycurse")
public final class FoxRageManager {
    private static final List<Rage> RAGES = new ArrayList<>();
    private static final String HIGHLIGHT_TEAM = "donkeycurse_fox_rage";

    private FoxRageManager() {}

    public static void launch(ServerLevel level, LivingEntity target, int spellLevel) {
        int foxCount = spellLevel;
        List<UUID> foxIds = new ArrayList<>(foxCount);

        for (int i = 0; i < foxCount; i++) {
            Fox fox = EntityType.FOX.create(level);
            if (fox == null) continue;

            double angle = (Math.PI * 2 * i / foxCount) + level.random.nextDouble() * 0.12;
            double radius = level.random.nextDouble() * 0.35;
            fox.moveTo(
                    target.getX() + Math.cos(angle) * radius,
                    target.getY() + 0.05,
                    target.getZ() + Math.sin(angle) * radius,
                    level.random.nextFloat() * 360,
                    0
            );
            fox.setPersistenceRequired();
            fox.setTarget(target);
            level.addFreshEntity(fox);
            foxIds.add(fox.getUUID());
        }

        String originalTeam = enableHighlight(level, target);
        RAGES.add(new Rage(level.dimension().location().toString(), target.getUUID(), foxIds,
                level.getGameTime() + 200, originalTeam));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Rage> iterator = RAGES.iterator();
        while (iterator.hasNext()) {
            Rage rage = iterator.next();
            ServerLevel level = findLevel(event, rage.dimension());
            if (level == null || level.getGameTime() >= rage.expireAt()) {
                removeFoxes(level, rage.foxIds());
                clearHighlight(level, level == null ? null : level.getEntity(rage.targetId()), rage.originalTeam());
                iterator.remove();
                continue;
            }

            Entity targetEntity = level.getEntity(rage.targetId());
            if (!(targetEntity instanceof LivingEntity target) || !target.isAlive()) {
                removeFoxes(level, rage.foxIds());
                clearHighlight(level, targetEntity instanceof LivingEntity living ? living : null,
                        rage.originalTeam());
                iterator.remove();
                continue;
            }

            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    target.getX(), target.getY() + target.getBbHeight() * 0.65, target.getZ(),
                    3, target.getBbWidth() * 0.5, target.getBbHeight() * 0.45,
                    target.getBbWidth() * 0.5, 0.0);
            if (level.getGameTime() % 2 == 0) {
                double radius = target.getBbWidth() * 0.72;
                for (int i = 0; i < 12; i++) {
                    double angle = (Math.PI * 2 * i) / 12;
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            target.getX() + Math.cos(angle) * radius,
                            target.getY() + 0.08,
                            target.getZ() + Math.sin(angle) * radius,
                            1, 0.03, 0.03, 0.03, 0.0);
                }
            }

            for (UUID foxId : rage.foxIds()) {
                Entity foxEntity = level.getEntity(foxId);
                if (!(foxEntity instanceof Fox fox) || !fox.isAlive()) continue;

                fox.setTarget(target);
                double distance = fox.distanceToSqr(target);
                if (distance > 4.5) {
                    if (level.getGameTime() % 10 == 0) {
                        fox.getNavigation().moveTo(target, 1.15);
                    }
                    continue;
                }

                if (distance <= 6.25 && level.getGameTime() >= nextAttack(foxId, level.getGameTime())) {
                    if (target.hurt(level.damageSources().mobAttack(fox), 2.5f)) {
                        target.knockback(1.0, fox.getX() - target.getX(), fox.getZ() - target.getZ());
                        NEXT_ATTACK.put(foxId, level.getGameTime() + 30);
                    }
                }
            }
        }
    }

    private static final java.util.Map<UUID, Long> NEXT_ATTACK = new java.util.HashMap<>();

    private static long nextAttack(UUID foxId, long now) {
        return NEXT_ATTACK.getOrDefault(foxId, now);
    }

    private static ServerLevel findLevel(ServerTickEvent.Post event, String dimension) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension().location().toString().equals(dimension)) return level;
        }
        return null;
    }

    private static void removeFoxes(ServerLevel level, List<UUID> foxIds) {
        if (level == null) return;
        for (UUID foxId : foxIds) {
            Entity fox = level.getEntity(foxId);
            if (fox != null) fox.discard();
            NEXT_ATTACK.remove(foxId);
        }
    }

    private static String enableHighlight(ServerLevel level, LivingEntity target) {
        ServerScoreboard scoreboard = level.getScoreboard();
        PlayerTeam originalTeam = scoreboard.getPlayerTeam(target.getScoreboardName());
        PlayerTeam highlightTeam = scoreboard.getPlayerTeam(HIGHLIGHT_TEAM);
        if (highlightTeam == null) {
            highlightTeam = scoreboard.addPlayerTeam(HIGHLIGHT_TEAM);
            highlightTeam.setColor(ChatFormatting.GREEN);
        }
        scoreboard.addPlayerToTeam(target.getScoreboardName(), highlightTeam);
        target.setGlowingTag(true);
        return originalTeam == null ? null : originalTeam.getName();
    }

    private static void clearHighlight(ServerLevel level, Entity target, String originalTeamName) {
        if (level == null) return;
        if (target != null) target.setGlowingTag(false);
        if (target == null) return;

        ServerScoreboard scoreboard = level.getScoreboard();
        PlayerTeam highlightTeam = scoreboard.getPlayerTeam(HIGHLIGHT_TEAM);
        try {
            if (highlightTeam != null && scoreboard.getPlayerTeam(target.getScoreboardName()) == highlightTeam) {
                scoreboard.removePlayerFromTeam(target.getScoreboardName(), highlightTeam);
            }
            if (originalTeamName != null) {
                PlayerTeam originalTeam = scoreboard.getPlayerTeam(originalTeamName);
                PlayerTeam currentTeam = scoreboard.getPlayerTeam(target.getScoreboardName());
                if (originalTeam != null && (currentTeam == null || currentTeam == highlightTeam)) {
                    scoreboard.addPlayerToTeam(target.getScoreboardName(), originalTeam);
                }
            }
        } catch (IllegalStateException ignored) {
            // The target or its team may have been removed by death or another mod.
        }
    }

    private record Rage(String dimension, UUID targetId, List<UUID> foxIds, long expireAt,
                        String originalTeam) {}
}
