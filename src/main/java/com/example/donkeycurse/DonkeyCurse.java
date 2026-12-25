package com.example.donkeycurse;

import com.example.donkeycurse.spell.DonkeyCurseSpell;
import com.example.donkeycurse.spell.FoxRageSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(DonkeyCurse.MOD_ID)
public final class DonkeyCurse {
    public static final String MOD_ID = "donkeycurse";
    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, MOD_ID);

    public static final Supplier<AbstractSpell> DONKEY_CURSE =
            SPELLS.register("donkey_curse", DonkeyCurseSpell::new);
    public static final Supplier<AbstractSpell> FOX_RAGE =
            SPELLS.register("fox_rage", FoxRageSpell::new);

    public DonkeyCurse(IEventBus modBus) {
        SPELLS.register(modBus);
    }
}
