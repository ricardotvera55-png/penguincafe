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

    /** brew.2: a café effect's level adds a quarter, not a whole again ("Arcane Focus II" = +25%): the penguins'
     *  Masterwork brews are a bit stronger, not double. */
    static final class Fx extends MobEffect {
        private record Mod(Holder<Attribute> attr, ResourceLocation id, double amount, Operation op) { }
        private final java.util.List<Mod> mods = new java.util.ArrayList<>();
        Fx(MobEffectCategory c, int color) { super(c, color); }
        static double scale(int amp) { return 1 + 0.25 * amp; }

        @Override public MobEffect addAttributeModifier(Holder<Attribute> a, ResourceLocation id, double amount, Operation op) {
            mods.add(new Mod(a, id, amount, op));
            return super.addAttributeModifier(a, id, amount, op);
        }
        @Override public void createModifiers(int amp, java.util.function.BiConsumer<Holder<Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> out) {
            for (Mod m : mods) out.accept(m.attr(), new net.minecraft.world.entity.ai.attributes.AttributeModifier(m.id(), m.amount() * scale(amp), m.op()));
        }
        @Override public void addAttributeModifiers(net.minecraft.world.entity.ai.attributes.AttributeMap map, int amp) {
            for (Mod m : mods) {
                var inst = map.getInstance(m.attr());
                if (inst == null) continue;
                inst.removeModifier(m.id());
                inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(m.id(), m.amount() * scale(amp), m.op()));
            }
        }
    }

    static Holder<Attribute> attr(String id) { return DeferredHolder.create(Registries.ATTRIBUTE, ResourceLocation.parse(id)); }
    static ResourceLocation rl(String p) { return PenguinCafe.id(p); }

    /** CD7: coffee's lift. Faster digging and swings; stacks with Farmer's Delight's Comfort. */
    public static final DeferredHolder<MobEffect, MobEffect> PERKED_UP = EFFECTS.register("perked_up", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x8B5A2B)
            .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, rl("perked_up_dig"), 0.3, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(Attributes.ATTACK_SPEED, rl("perked_up_swing"), 0.15, Operation.ADD_MULTIPLIED_BASE));

    /** CD7: one cup too many. Shaky hands (the view trembles, blows land a little lighter). */
    public static final DeferredHolder<MobEffect, MobEffect> JITTERS = EFFECTS.register("jitters", () -> new Fx(MobEffectCategory.HARMFUL, 0x3B2416)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, rl("jitters_hands"), -0.1, Operation.ADD_MULTIPLIED_TOTAL));

    /** CM1 Arcane Espresso: mana comes back faster. */
    public static final DeferredHolder<MobEffect, MobEffect> ARCANE_FOCUS = EFFECTS.register("arcane_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x6D4CC9)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("arcane_focus"), 0.75, Operation.ADD_VALUE));

    /** CM4 Ristretto Elixir: shorter cooldowns; the Jitters follow when it wears off. */
    public static final DeferredHolder<MobEffect, MobEffect> RISTRETTO_RUSH = EFFECTS.register("ristretto_rush", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x2A1408)
            .addAttributeModifier(attr("irons_spellbooks:cooldown_reduction"), rl("ristretto_rush"), 0.35, Operation.ADD_VALUE));

    /** CM5 Cold Brew of Focus (his): Ice and Aurora's Glacial spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> COLD_FOCUS = EFFECTS.register("cold_focus", () -> {
        MobEffect e = new Fx(MobEffectCategory.BENEFICIAL, 0x9FD8F0)
                .addAttributeModifier(attr("irons_spellbooks:ice_spell_power"), rl("cold_focus_ice"), 0.3, Operation.ADD_MULTIPLIED_BASE);
        if (ModList.get().isLoaded("auroragrimoire"))
            e.addAttributeModifier(attr("auroragrimoire:glacial_spell_power"), rl("cold_focus_glacial"), 0.3, Operation.ADD_MULTIPLIED_BASE);
        return e;
    });

    /** CM6 Cosmic Latte and (brew.3) her Cosmic London Fog: Ender spell power; her Astral Expansion reads this effect for
     *  her staff spells (+30%). */
    public static final DeferredHolder<MobEffect, MobEffect> COSMIC_FOCUS = EFFECTS.register("cosmic_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xF2E3C6)
            .addAttributeModifier(attr("irons_spellbooks:ender_spell_power"), rl("cosmic_focus_ender"), 0.3, Operation.ADD_MULTIPLIED_BASE));

    /** brew.2 Caramel Magic Latte (his Coffee Run cup): spell power, mana back faster, a little quicker casting. */
    public static final DeferredHolder<MobEffect, MobEffect> CARAMEL_FOCUS = EFFECTS.register("caramel_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xC98B4A)
            .addAttributeModifier(attr("irons_spellbooks:spell_power"), rl("caramel_focus_power"), 0.18, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("caramel_focus_regen"), 0.6, Operation.ADD_VALUE)
            .addAttributeModifier(attr("irons_spellbooks:cast_time_reduction"), rl("caramel_focus_cast"), 0.08, Operation.ADD_VALUE));

    // brew.9 (his "more magical ones"): one focus for each school of magic, and two for every school at once.
    static MobEffect school(int color, String school, String key) {
        return new Fx(MobEffectCategory.BENEFICIAL, color)
                .addAttributeModifier(attr("irons_spellbooks:" + school + "_spell_power"), rl(key), 0.3, Operation.ADD_MULTIPLIED_BASE);
    }
    /** Cinder Roast: Fire spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> CINDER_FOCUS = EFFECTS.register("cinder_focus", () -> school(0xE0601E, "fire", "cinder_focus"));
    /** Thunderhead Shot: Lightning spell power, and you move faster while casting. */
    public static final DeferredHolder<MobEffect, MobEffect> STORM_FOCUS = EFFECTS.register("storm_focus", () -> school(0x7FB8E8, "lightning", "storm_focus")
            .addAttributeModifier(attr("irons_spellbooks:casting_movespeed"), rl("storm_focus_move"), 0.25, Operation.ADD_VALUE));
    /** Sanctified Macchiato: Holy spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> HOLY_FOCUS = EFFECTS.register("holy_focus", () -> school(0xF3E2A0, "holy", "holy_focus"));
    /** Bloodmoon Ristretto: Blood spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> BLOOD_FOCUS = EFFECTS.register("blood_focus", () -> school(0x9A1424, "blood", "blood_focus"));
    /** Evoker's Cortado: Evocation spell power and stronger summons. */
    public static final DeferredHolder<MobEffect, MobEffect> EVOKER_FOCUS = EFFECTS.register("evoker_focus", () -> school(0x4E9A6B, "evocation", "evoker_focus")
            .addAttributeModifier(attr("irons_spellbooks:summon_damage"), rl("evoker_focus_summon"), 0.15, Operation.ADD_MULTIPLIED_BASE));
    /** Wildwood Mocha: Nature spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> WILD_FOCUS = EFFECTS.register("wild_focus", () -> school(0x6E9A3A, "nature", "wild_focus"));
    /** Abyssal Black Brew: Eldritch spell power. */
    public static final DeferredHolder<MobEffect, MobEffect> ABYSS_FOCUS = EFFECTS.register("abyss_focus", () -> school(0x3A2C6B, "eldritch", "abyss_focus"));
    /** Moonlit Mana Latte: a bigger mana pool, and it fills faster. */
    public static final DeferredHolder<MobEffect, MobEffect> MOONLIT_FOCUS = EFFECTS.register("moonlit_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x9C8BE0)
            .addAttributeModifier(attr("irons_spellbooks:max_mana"), rl("moonlit_focus_mana"), 150, Operation.ADD_VALUE)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("moonlit_focus_regen"), 0.5, Operation.ADD_VALUE));
    /** Archmage's Latte: every spell stronger, quicker to cast and quicker to come back. */
    public static final DeferredHolder<MobEffect, MobEffect> ARCHMAGE_FOCUS = EFFECTS.register("archmage_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xE0B04A)
            .addAttributeModifier(attr("irons_spellbooks:spell_power"), rl("archmage_focus_power"), 0.15, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(attr("irons_spellbooks:cooldown_reduction"), rl("archmage_focus_cooldown"), 0.12, Operation.ADD_VALUE)
            .addAttributeModifier(attr("irons_spellbooks:cast_time_reduction"), rl("archmage_focus_cast"), 0.10, Operation.ADD_VALUE));

    // brew.9, second ten
    /** Spellweaver's Mocha: much quicker casting, mana back faster. */
    public static final DeferredHolder<MobEffect, MobEffect> SPELLWEAVER_FOCUS = EFFECTS.register("spellweaver_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xD07AE0)
            .addAttributeModifier(attr("irons_spellbooks:cast_time_reduction"), rl("spellweaver_cast"), 0.25, Operation.ADD_VALUE)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("spellweaver_regen"), 0.4, Operation.ADD_VALUE));
    /** Runic Cold Foam: spells hurt you less. */
    public static final DeferredHolder<MobEffect, MobEffect> RUNEGUARD = EFFECTS.register("runeguard", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x3E6FD8)
            .addAttributeModifier(attr("irons_spellbooks:spell_resist"), rl("runeguard"), 0.2, Operation.ADD_VALUE));
    /** Wyrmfire Espresso: Fire and Lightning spells together. */
    public static final DeferredHolder<MobEffect, MobEffect> WYRMFIRE = EFFECTS.register("wyrmfire", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xC23AA0)
            .addAttributeModifier(attr("irons_spellbooks:fire_spell_power"), rl("wyrmfire_fire"), 0.25, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(attr("irons_spellbooks:lightning_spell_power"), rl("wyrmfire_lightning"), 0.25, Operation.ADD_MULTIPLIED_BASE));
    /** Golem's Grind: hard to knock back, harder skin. */
    public static final DeferredHolder<MobEffect, MobEffect> GOLEM_GRIT = EFFECTS.register("golem_grit", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x9A9A9A)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, rl("golem_grit_kb"), 0.5, Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.ARMOR, rl("golem_grit_armor"), 4, Operation.ADD_VALUE));
    /** Chronomancer's Cold Brew: spells come back much sooner (no Jitters, unlike the Ristretto). */
    public static final DeferredHolder<MobEffect, MobEffect> CHRONO_FOCUS = EFFECTS.register("chrono_focus", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xE6C86E)
            .addAttributeModifier(attr("irons_spellbooks:cooldown_reduction"), rl("chrono_focus"), 0.25, Operation.ADD_VALUE));

    /** brew.9 Masterwork: every Masterwork cup inspires its drinker (all spells, blows and mana a little better). */
    public static final DeferredHolder<MobEffect, MobEffect> INSPIRED = EFFECTS.register("inspired", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xFFD24A)
            .addAttributeModifier(attr("irons_spellbooks:spell_power"), rl("inspired_power"), 0.10, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, rl("inspired_damage"), 0.10, Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("inspired_regen"), 0.3, Operation.ADD_VALUE));

    /** CX2 Coffee hour: near a Penguin Café, mana comes back a little faster. */
    public static final DeferredHolder<MobEffect, MobEffect> COFFEE_HOUR = EFFECTS.register("coffee_hour", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xC69C6D)
            .addAttributeModifier(attr("irons_spellbooks:mana_regen"), rl("coffee_hour"), 0.35, Operation.ADD_VALUE));

    /** CM7 Tasseography: the four omens the grounds can show. */
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_CROWN = EFFECTS.register("omen_crown", () -> new Fx(MobEffectCategory.BENEFICIAL, 0xE8C547)
            .addAttributeModifier(attr("irons_spellbooks:spell_power"), rl("omen_crown"), 0.2, Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_BIRD = EFFECTS.register("omen_bird", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x8FC9E8)
            .addAttributeModifier(attr("irons_spellbooks:cast_time_reduction"), rl("omen_bird"), 0.2, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_FISH = EFFECTS.register("omen_fish", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x4C7FD0)
            .addAttributeModifier(attr("irons_spellbooks:max_mana"), rl("omen_fish"), 100, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> OMEN_HORSESHOE = EFFECTS.register("omen_horseshoe", () -> new Fx(MobEffectCategory.BENEFICIAL, 0x7BC96F)
            .addAttributeModifier(Attributes.LUCK, rl("omen_horseshoe"), 3, Operation.ADD_VALUE));
}
