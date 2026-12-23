package com.example.donkeycurse.transformation;

import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.EnumMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Experimental living-entity-backed donkey proxy. The original entity remains
 * intact; a vanilla Donkey is the visible, AI-controlled and mountable body.
 */
@EventBusSubscriber(modid = "donkeycurse")
public final class DonkeyTransformationManager {
    private static final Map<UUID, Transformation> BY_DONKEY = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> DONKEY_BY_ENTITY = new ConcurrentHashMap<>();
    private static final Map<UUID, Projectile> PROJECTILES = new ConcurrentHashMap<>();

    private DonkeyTransformationManager() {}

    public static boolean isTransformed(LivingEntity entity) {
        return DONKEY_BY_ENTITY.containsKey(entity.getUUID());
    }

    public static void transform(LivingEntity target, int durationTicks) {
        if (!(target.level() instanceof ServerLevel level)
                || !target.isAlive() || isTransformed(target)) return;

        Donkey donkey = new Donkey(net.minecraft.world.entity.EntityType.DONKEY, level);
        donkey.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), 0);
        donkey.setTamed(true);
        donkey.setPersistenceRequired();
        donkey.setCustomName(Component.translatable("entity.donkeycurse.cursed_donkey"));
        if (target instanceof Player) {
            donkey.equipSaddle(new ItemStack(Items.SADDLE), null);
        }

        if (!level.addFreshEntity(donkey)) return;

        Map<EquipmentSlot, ItemStack> hiddenEquipment = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
                EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            hiddenEquipment.put(slot, target.getItemBySlot(slot).copy());
            target.setItemSlot(slot, ItemStack.EMPTY);
        }

        GameType previousGameType = null;
        if (target instanceof ServerPlayer serverPlayer) {
            previousGameType = serverPlayer.gameMode.getGameModeForPlayer();
            serverPlayer.setGameMode(GameType.SPECTATOR);
            serverPlayer.setCamera(serverPlayer);
        }

        Transformation state = new Transformation(
                target.getUUID(), level.getGameTime() + durationTicks,
                hiddenEquipment, previousGameType);
        BY_DONKEY.put(donkey.getUUID(), state);
        DONKEY_BY_ENTITY.put(target.getUUID(), donkey.getUUID());

        target.setInvisible(true);
        if (target instanceof Player) {
            target.noPhysics = true;
            target.setDeltaMovement(Vec3.ZERO);
            target.teleportTo(donkey.getX(), donkey.getY(), donkey.getZ());
        } else {
            target.noPhysics = true;
            target.setDeltaMovement(Vec3.ZERO);
            target.teleportTo(donkey.getX(), donkey.getY(), donkey.getZ());
        }
    }

    public static void launchProjectile(LivingEntity caster, LivingEntity target, int durationTicks) {
        if (!(caster.level() instanceof ServerLevel level) || !caster.isAlive() || !target.isAlive()) return;

        ArmorStand projectile = new ArmorStand(net.minecraft.world.entity.EntityType.ARMOR_STAND, level);
        projectile.moveTo(caster.getEyePosition().x,
                caster.getEyePosition().y - 0.2,
                caster.getEyePosition().z,
                caster.getYRot(), caster.getXRot());
        projectile.setInvisible(true);
        projectile.setNoGravity(true);
        projectile.setNoBasePlate(true);

        if (!level.addFreshEntity(projectile)) return;
        PROJECTILES.put(projectile.getUUID(),
                new Projectile(target.getUUID(), durationTicks, level.getGameTime() + 100));
    }

    private static LivingEntity findTarget(ServerLevel level, UUID entityId) {
        Entity entity = level.getEntity(entityId);
        if (entity instanceof LivingEntity livingEntity) return livingEntity;
        if (entityId != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entityId);
            if (player != null) return player;
        }
        return null;
    }

    private static void restore(ServerLevel level, UUID donkeyId, Transformation state) {
        Entity donkey = level.getEntity(donkeyId);
        double x = donkey == null ? 0 : donkey.getX();
        double y = donkey == null ? 0 : donkey.getY();
        double z = donkey == null ? 0 : donkey.getZ();

        LivingEntity proxyTarget = findTarget(level, state.entityId());
        if (proxyTarget instanceof ServerPlayer serverPlayer) {
            serverPlayer.setCamera(null);
            if (state.previousGameType() != null) {
                serverPlayer.setGameMode(state.previousGameType());
            }
        }
        if (donkey != null) donkey.discard();

        LivingEntity target = findTarget(level, state.entityId());
        if (target != null) {
            target.setInvisible(false);
            target.noPhysics = false;
            target.setDeltaMovement(Vec3.ZERO);
            for (Map.Entry<EquipmentSlot, ItemStack> entry : state.hiddenEquipment().entrySet()) {
                target.setItemSlot(entry.getKey(), entry.getValue().copy());
            }
            if (donkey != null) target.teleportTo(x, y, z);
        }
        BY_DONKEY.remove(donkeyId);
        DONKEY_BY_ENTITY.remove(state.entityId());
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Donkey donkey) || donkey.level().isClientSide) return;

        synchronizeOrExpire(donkey);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 600 == 0) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                maybeSpawnCursedDonkey(level);
            }
        }

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (isLockedProxyPlayer(player)) {
                player.setDeltaMovement(Vec3.ZERO);
                player.noPhysics = true;
                player.closeContainer();
            }
        }

        for (UUID projectileId : PROJECTILES.keySet()) {
            Entity projectileEntity = null;
            ServerLevel projectileLevel = null;
            for (ServerLevel level : event.getServer().getAllLevels()) {
                projectileEntity = level.getEntity(projectileId);
                if (projectileEntity != null) {
                    projectileLevel = level;
                    break;
                }
            }
            Projectile projectile = PROJECTILES.get(projectileId);
            if (projectileEntity instanceof ArmorStand projectileStand
                    && projectileLevel != null && projectile != null) {
                LivingEntity target = findTarget(projectileLevel, projectile.targetId());
                if (target == null || !target.isAlive()
                        || projectileLevel.getGameTime() >= projectile.expiresAt()) {
                    projectileStand.discard();
                    PROJECTILES.remove(projectileId);
                    continue;
                }

                Vec3 direction = target.getBoundingBox().getCenter()
                        .subtract(projectileStand.position()).normalize();
                Vec3 next = projectileStand.position().add(direction.scale(0.5));
                projectileStand.teleportTo(next.x, next.y, next.z);
                projectileLevel.sendParticles(ParticleTypes.ENCHANT,
                        projectileStand.getX(), projectileStand.getY() + 0.8,
                        projectileStand.getZ(), 3, 0.08, 0.08, 0.08, 0.02);

                if (projectileStand.distanceToSqr(target) <= 1.44) {
                    projectileStand.discard();
                    PROJECTILES.remove(projectileId);
                    transform(target, projectile.durationTicks());
                }
            } else {
                PROJECTILES.remove(projectileId);
            }
        }

        for (UUID donkeyId : BY_DONKEY.keySet()) {
            Entity entity = null;
            for (ServerLevel level : event.getServer().getAllLevels()) {
                entity = level.getEntity(donkeyId);
                if (entity != null) break;
            }
            if (entity instanceof Donkey donkey) synchronizeOrExpire(donkey);
        }
    }

    private static void maybeSpawnCursedDonkey(ServerLevel level) {
        if (level.players().isEmpty() || level.random.nextInt(120) != 0) return;

        ServerPlayer player = level.players().get(level.random.nextInt(level.players().size()));
        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double distance = 24.0 + level.random.nextDouble() * 24.0;
        int x = (int) Math.round(player.getX() + Math.cos(angle) * distance);
        int z = (int) Math.round(player.getZ() + Math.sin(angle) * distance);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight()) return;

        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos.below()).isValidSpawn(
                level, pos.below(), net.minecraft.world.entity.EntityType.DONKEY)) return;

        Donkey donkey = new Donkey(net.minecraft.world.entity.EntityType.DONKEY, level);
        donkey.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                level.random.nextFloat() * 360.0f, 0);
        donkey.setCustomName(Component.translatable("entity.donkeycurse.cursed_donkey"));
        donkey.setPersistenceRequired();
        level.addFreshEntity(donkey);
    }

    private static void synchronizeOrExpire(Donkey donkey) {
        Transformation state = BY_DONKEY.get(donkey.getUUID());
        if (state == null || !(donkey.level() instanceof ServerLevel level)) return;

        if (level.getGameTime() >= state.expiresAt()) {
            restore(level, donkey.getUUID(), state);
            return;
        }

        LivingEntity target = findTarget(level, state.entityId());
        if (target == null || !target.isAlive()) {
            restore(level, donkey.getUUID(), state);
            return;
        }

        target.setInvisible(true);
        if (target instanceof Player) {
            target.noPhysics = true;
            target.setDeltaMovement(Vec3.ZERO);
            target.teleportTo(donkey.getX(), donkey.getY() + 1.0, donkey.getZ());
            if (target instanceof ServerPlayer serverPlayer) {
                if (serverPlayer.getCamera() != serverPlayer) serverPlayer.setCamera(serverPlayer);
                serverPlayer.setDeltaMovement(Vec3.ZERO);
                serverPlayer.noPhysics = true;
            }
        } else {
            target.noPhysics = true;
            target.setDeltaMovement(Vec3.ZERO);
            target.teleportTo(donkey.getX(), donkey.getY(), donkey.getZ());
            target.setYRot(donkey.getYRot());
            target.setXRot(donkey.getXRot());
        }

    }

    private static boolean isLockedProxyPlayer(Player player) {
        UUID donkeyId = DONKEY_BY_ENTITY.get(player.getUUID());
        return donkeyId != null && BY_DONKEY.containsKey(donkeyId);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof Player player && isLockedProxyPlayer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player && isLockedProxyPlayer(player)) {
            player.closeContainer();
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level) cleanup(level, entity);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        UUID donkeyId = null;
        Transformation state = null;

        if (entity instanceof Donkey) {
            state = BY_DONKEY.get(entity.getUUID());
            if (state != null) donkeyId = entity.getUUID();
        } else {
            donkeyId = DONKEY_BY_ENTITY.get(entity.getUUID());
            if (donkeyId != null) state = BY_DONKEY.get(donkeyId);
        }

        if (state == null || donkeyId == null) return;

        event.setCanceled(true);
        restore(level, donkeyId, state);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.level() instanceof ServerLevel level) {
            cleanup(level, player);
        }
    }

    private static void cleanup(ServerLevel level, LivingEntity entity) {
        UUID donkeyId = DONKEY_BY_ENTITY.get(entity.getUUID());
        if (donkeyId == null) {
            entity.setInvisible(false);
            entity.noPhysics = false;
            return;
        }
        Transformation state = BY_DONKEY.get(donkeyId);
        if (state != null) restore(level, donkeyId, state);
        else {
            DONKEY_BY_ENTITY.remove(entity.getUUID());
            entity.setInvisible(false);
            entity.noPhysics = false;
        }
    }

    private record Transformation(UUID entityId, long expiresAt,
                                  Map<EquipmentSlot, ItemStack> hiddenEquipment,
                                  GameType previousGameType) {}
    private record Projectile(UUID targetId, int durationTicks, long expiresAt) {}
}
