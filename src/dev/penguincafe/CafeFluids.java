package dev.penguincafe;

import io.redspace.ironsspellbooks.fluids.NoopFluid;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The coffees as Alchemist Cauldron liquids (the way Iron's keeps its inks and elixirs: a fluid that never exists in the
 * world, only in the cauldron). Same ids as the bottled drinks, so the cauldron recipes read naturally.
 */
public final class CafeFluids {
    private CafeFluids() { }

    static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, PenguinCafe.ID);
    static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, PenguinCafe.ID);

    public record Liquid(DeferredHolder<FluidType, FluidType> type, DeferredHolder<Fluid, NoopFluid> fluid, int color) { }

    /** name -> colour (ARGB) in the cauldron. */
    public static final Map<String, Liquid> ALL = new LinkedHashMap<>();

    static {
        add("moka_espresso", 0xFF3B2314);
        add("arcane_espresso", 0xFF5B3A8C);
        add("mana_mocha", 0xFF6A4BB0);
        add("ristretto_elixir", 0xFF1E0F07);
        add("cold_brew_of_focus", 0xFF5C7F96);
        add("cosmic_latte", 0xFFF2E3C6);
        add("caramel_magic_latte", 0xFFC98B4A);
        add("espresso_ink", 0xFF24140A);
    }

    private static void add(String name, int color) {
        DeferredHolder<FluidType, FluidType> type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create()));
        @SuppressWarnings("unchecked") DeferredHolder<Fluid, NoopFluid>[] self = new DeferredHolder[1];
        self[0] = FLUIDS.register(name, () -> new NoopFluid(new BaseFlowingFluid.Properties(type::get, () -> self[0].get(), () -> self[0].get())));
        ALL.put(name, new Liquid(type, self[0], color));
    }
}
