package com.example.donkeycurse.spell;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = "donkeycurse")
public final class FoxRageSpell extends AbstractSpell {
    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("donkeycurse", "fox_rage");
    private static final Map<UUID, Integer> PENDING_LEVELS = new HashMap<>();

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(105)
            .setAllowCrafting(true)
            .build();

    public FoxRageSpell() {
        baseManaCost = 40;
        manaCostPerLevel = 15;
        baseSpellPower = 0;
        spellPowerPerLevel = 0;
        castTime = 0;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData magicData) {
        return Utils.preCastTargetHelper(level, entity, magicData, this, 32, 0.35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity,
                       CastSource castSource, MagicData magicData) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)
                || !(entity instanceof ServerPlayer)) return;

        LivingEntity target = magicData.getAdditionalCastData() instanceof TargetEntityCastData castData
                ? castData.getTarget(serverLevel)
                : null;
        if (target == null || target == entity || !target.isAlive()) return;

        PENDING_LEVELS.put(entity.getUUID(), spellLevel);
        FoxRageManager.launch(serverLevel, target, spellLevel);
    }

    @SubscribeEvent
    public static void onCooldownAdded(SpellCooldownAddedEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player)
                || event.getSpell() == null
                || !ID.equals(event.getSpell().getSpellResource())) return;

        Integer spellLevel = PENDING_LEVELS.remove(player.getUUID());
        if (spellLevel == null) return;

        int seconds = switch (spellLevel) {
            case 1 -> 105;
            case 2 -> 90;
            case 3 -> 75;
            case 4 -> 60;
            default -> 45;
        };
        event.setEffectiveCooldown(seconds * 20);
    }
}
