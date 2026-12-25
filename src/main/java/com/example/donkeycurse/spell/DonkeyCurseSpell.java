package com.example.donkeycurse.spell;

import com.example.donkeycurse.transformation.DonkeyTransformationManager;
import io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = "donkeycurse")
public final class DonkeyCurseSpell extends AbstractSpell {
    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("donkeycurse", "donkey_curse");
    private static final Map<UUID, Integer> PENDING_LEVELS = new HashMap<>();

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.ELDRITCH_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(75)
            .build();

    public DonkeyCurseSpell() {
        baseManaCost = 35;
        manaCostPerLevel = 15;
        baseSpellPower = 0;
        spellPowerPerLevel = 0;
        castTime = 20;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData magicData) {
        return Utils.preCastTargetHelper(level, entity, magicData, this, 48, 0.35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity,
                       CastSource castSource, MagicData magicData) {
        if (level.isClientSide || !(entity instanceof ServerPlayer caster)
                || !(level instanceof ServerLevel serverLevel)) return;

        LivingEntity target = magicData.getAdditionalCastData() instanceof TargetEntityCastData castData
                ? castData.getTarget(serverLevel)
                : null;
        if (target == null || target == caster || !target.isAlive()
                || !(target instanceof ServerPlayer || target instanceof Zombie)
                || DonkeyTransformationManager.isTransformed(target)) return;

        int durationSeconds = switch (spellLevel) {
            case 1 -> 5;
            case 2 -> 10;
            default -> 15;
        };
        int durationTicks = 20 * durationSeconds;
        PENDING_LEVELS.put(caster.getUUID(), spellLevel);
        DonkeyTransformationManager.launchProjectile(caster, target, durationTicks);
    }

    @SubscribeEvent
    public static void onCooldownAdded(SpellCooldownAddedEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player)
                || event.getSpell() == null
                || !ID.equals(event.getSpell().getSpellResource())) return;

        Integer spellLevel = PENDING_LEVELS.remove(player.getUUID());
        if (spellLevel == null) return;

        int seconds = switch (spellLevel) {
            case 1 -> 75;
            case 2 -> 60;
            default -> 45;
        };
        event.setEffectiveCooldown(seconds * 20);
    }
}
