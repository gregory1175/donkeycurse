package com.example.donkeycurse.loot;

import com.example.donkeycurse.DonkeyCurse;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@EventBusSubscriber(modid = DonkeyCurse.MOD_ID)
public final class DonkeyCurseLoot {
    private DonkeyCurseLoot() {}

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String poolResource = getPoolResource(event.getName());
        if (poolResource == null) return;

        LootTable source = loadTable("/data/donkeycurse/loot_table/" + poolResource, event.getRegistries());
        LootPool pool = source == null ? null : source.getPool("donkey_curse");
        if (pool != null) event.getTable().addPool(pool);

        String foxPoolResource = getFoxPoolResource(event.getName());
        if (foxPoolResource != null) {
            LootTable foxSource = loadTable("/data/donkeycurse/loot_table/" + foxPoolResource,
                    event.getRegistries());
            LootPool foxPool = foxSource == null ? null : foxSource.getPool("foxes_rage");
            if (foxPool != null) event.getTable().addPool(foxPool);
        }
    }

    private static String getPoolResource(ResourceLocation table) {
        String name = table.toString();

        if (name.equals("minecraft:chests/end_city_treasure")) {
            return "donkey_curse_high.json";
        }
        if (name.equals("minecraft:chests/nether_bridge")
                || name.equals("minecraft:chests/stronghold_corridor")
                || name.equals("minecraft:chests/stronghold_crossing")
                || name.equals("minecraft:chests/stronghold_library")
                || name.equals("minecraft:chests/bastion_treasure")
                || name.equals("minecraft:chests/bastion_other")) {
            return "donkey_curse_mid.json";
        }
        if (name.equals("minecraft:chests/simple_dungeon")
                || name.equals("minecraft:chests/abandoned_mineshaft")
                || name.startsWith("minecraft:chests/village_")) {
            return "donkey_curse_low.json";
        }
        return null;
    }

    private static String getFoxPoolResource(ResourceLocation table) {
        String name = table.toString();

        if (name.equals("irons_spellbooks:chests/mangrove_hut")) {
            return "foxes_rage_nature.json";
        }
        if (name.equals("minecraft:chests/end_city_treasure")) {
            return "foxes_rage_high.json";
        }
        if (name.equals("minecraft:chests/nether_bridge")
                || name.equals("minecraft:chests/stronghold_corridor")
                || name.equals("minecraft:chests/stronghold_crossing")
                || name.equals("minecraft:chests/stronghold_library")
                || name.equals("minecraft:chests/bastion_treasure")
                || name.equals("minecraft:chests/bastion_other")) {
            return "foxes_rage_mid.json";
        }
        if (name.equals("minecraft:chests/simple_dungeon")
                || name.equals("minecraft:chests/abandoned_mineshaft")
                || name.startsWith("minecraft:chests/village_")) {
            return "foxes_rage_low.json";
        }
        return null;
    }

    private static LootTable loadTable(String resourcePath, net.minecraft.core.HolderLookup.Provider registries) {
        try (InputStream input = DonkeyCurseLoot.class.getResourceAsStream(resourcePath)) {
            if (input == null) return null;
            String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            RegistryOps<com.google.gson.JsonElement> ops =
                    RegistryOps.create(JsonOps.INSTANCE, registries);
            return LootTable.DIRECT_CODEC.parse(ops, JsonParser.parseString(json))
                    .getOrThrow();
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load Donkey Curse loot table " + resourcePath, exception);
        }
    }
}
