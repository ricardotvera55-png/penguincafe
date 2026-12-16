package dev.penguincafe;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The café's effects. Iron's (and Aurora's) attributes are named, not linked: their holders are looked up when an effect
 * is applied, so the order the mods register in does not matter.
 */
public final class CafeEffects {
    private CafeEffects() { }

    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, PenguinCafe.ID);

    static final class Fx extends MobEffect {
        Fx(MobEffectCategory c, int color) { super(c, color); }
    }

    static Holder<Attribute> attr(String id) { return DeferredHolder.create(Registries.ATTRIBUTE, ResourceLocation.parse(id)); }
    static ResourceLocation rl(String p) { return PenguinCafe.id(p); }

    /** CD7: coffee's lift. Faster digging and swings; stacks with Farmer's Delight's Comfort. */
    public static final DeferredHolder<MobEffect, MobEffect> PERKED_UP = EFFECTS.register("perked_up", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x8B5A2B)
            .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, rl("perked_up_dig"), 0.2, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(Attributes.ATTACK_SPEED, rl("perked_up_swing"), 0.1, Operation.ADD_MULTIPLIED_BASE));

    /** CD7: one cup too many. Shaky hands (the view trembles, blows land a little lighter). */
    public static final DeferredHolder<MobEffect, MobEffect> JITTERS = EFFECTS.register("jitters", () -> new Fx(MobEffectCategory.HARMFUL, 0x3B2416)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, rl("jitters_hands"), -0.1, Operation.ADD_MULTIPLIED_TOTAL));

    /** CM1 Arcane Espresso: mana comes back faster. */
    public static final DeferredHolder<MobEffect, MobEffect> ARCANE_FOCUS = EFFECTS.register("arcane_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x6D4CC9)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("arcane_focus"), 0.5, Operation.ADD_VALUE));

    /** CM4 Ristretto Elixir: shorter cooldowns; the Jitters follow when it wears off. */
    public static final DeferredHolder<MobEffect, MobEffect> RISTRETTO_RUSH = EFFECTS.register("ristretto_rush", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x2A1408)
            .addAttributeModifier(attr("irons_spellbooks:cooldown_reduction"), rl("ristretto_rush"), 0.25, Operation.ADD_VALUE));

    /** CM5 Cold Brew of Focus (his): Ice and Aurora's Glacial spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> COLD_FOCUS = EFFECTS.register("cold_focus", () -> {
        MobEffect e = new Fx(MobEffectCategory.BENEFICIAL, 0x9FD8F0)
                .addAttributeModifier(attr("irons_spellbooks:ice_spell_power"), rl("cold_focus_ice"), 0.2, Operation.ADD_MULTIPLIED_BASE);
        if (ModList.get().isLoaded("auroragrimoire"))
            e.addAttributeModifier(attr("auroragrimoire:glacial_spell_power"), rl("cold_focus_glacial"), 0.2, Operation.ADD_MULTIPLIED_BASE);
        return e;
    });

    /** CM6 Cosmic Latte (hers): Ender spell power; her Astral Expansion reads this effect for her staff spells (+20%). */
    public static final DeferredHolder<MobEffect, MobEffect> COSMIC_FOCUS = EFFECTS.register("cosmic_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xF2E3C6)
            .addAttributeModifier(attr("irons_spellbooks:ender_spell_power"), rl("cosmic_focus_ender"), 0.2, Operation.ADD_MULTIPLIED_BASE));

    /** CX2 Coffee hour: near a Penguin Café, mana comes back a little faster. */
    public static final DeferredHolder<MobEffect, MobEffect> COFFEE_HOUR = EFFECTS.register("coffee_hour", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xC69C6D)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("coffee_hour"), 0.25, Operation.ADD_VALUE));

    /** CM7 Tasseography: the four omens the grounds can show. */
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_CROWN = EFFECTS.register("omen_crown", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xE8C547)
            .addAttributeModifier(attr("irons_spellbooks:spell_power"), rl("omen_crown"), 0.15, Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_BIRD = EFFECTS.register("omen_bird", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x8FC9E8)
            .addAttributeModifier(attr("irons_spellbooks:cast_time_reduction"), rl("omen_bird"), 0.15, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_FISH = EFFECTS.register("omen_fish", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x4C7FD0)
            .addAttributeModifier(attr("irons_spellbooks:max_mana"), rl("omen_fish"), 75, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_HORSESHOE = EFFECTS.register("omen_horseshoe", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x7BC96F)
            .addAttributeModifier(Attributes.LUCK, rl("omen_horseshoe"), 2, Operation.ADD_VALUE));
}
