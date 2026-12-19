package dev.penguincafe;

import io.redspace.ironsspellbooks.item.SpellBook;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import vectorwing.farmersdelight.common.block.FeastBlock;
import vectorwing.farmersdelight.common.block.PieBlock;
import vectorwing.farmersdelight.common.registry.ModEffects;

/**
 * Penguin Café (Ricardo, 2026-12-16): coffee for Farmer's Delight, Iron's Spells and his penguins. His picks: all of the
 * kitchen (CD1-CD8), all of the magic (CM1-CM8), the café (CP6) and the Coffee hour / Arcane Café / Tiramisu mana / her
 * cup (CX1-CX4). The penguins' own parts (Barista, Coffee Run, the café break) live in Penguin Pals.
 */
@Mod(PenguinCafe.ID)
public final class PenguinCafe {
    public static final String ID = "penguincafe";
    static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    // ------------------------------------------------------------------ beans (CD1, CD2, CD8)
    public static final DeferredItem<Item> GREEN_BEANS = plain("green_coffee_beans", "Cut from Pam's coffee cherries. Roast them in a Skillet (or on a campfire).");
    public static final DeferredItem<Item> LIGHT_ROAST = plain("light_roast_beans", "Roast again for Medium. Light roast goes in any coffee from the Cooking Pot.");
    public static final DeferredItem<Item> MEDIUM_ROAST = plain("medium_roast_beans", "For the Cezve (Turkish coffee). Roast again for Dark.");
    public static final DeferredItem<Item> DARK_ROAST = plain("dark_roast_beans", "For the Moka Pot and the Alchemist Cauldron. Roast again and they burn.");
    public static final DeferredItem<Item> BURNT_BEANS = plain("burnt_coffee_beans", "Too far. Only good for compost now.");
    public static final DeferredItem<Item> SPENT_GROUNDS = plain("spent_coffee_grounds", "Used grounds: compost them, or mix them into Organic Compost.");
    public static final DeferredItem<Item> CASCARA = plain("cascara", "The dried coffee-cherry skins. Brew Cascara Tea in the Cooking Pot.");

    /** CM7: what the Cezve's Turkish coffee leaves: flip the cup and read the grounds (registered first: the coffee hands it back). */
    public static final DeferredItem<Item> CUP_OF_GROUNDS = ITEMS.register("cup_of_grounds", () -> new Tasseography(new Item.Properties().stacksTo(16)));
    static final Supplier<Item> CUP_OF_GROUNDS_ITEM = () -> CUP_OF_GROUNDS.get();

    // ------------------------------------------------------------------ drinks (CD3, CD4)
    public static final DeferredItem<Item> MOKA_ESPRESSO = ITEMS.register("moka_espresso", () -> drinkT(1, 3600, "From the Moka Pot. A small, strong cup.")
            .fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(MobEffects.DIG_SPEED, 1200, 1));
    public static final DeferredItem<Item> TURKISH_COFFEE = ITEMS.register("turkish_coffee", () -> new Treat(drinkProps(2, PenguinCafe.CUP_OF_GROUNDS_ITEM), true, true, 4800, 0,
            "From the Cezve. Leaves the grounds in the cup: flip it and read your fortune.")
            .fine(MobEffects.LUCK, 6000, 0).master(MobEffects.NIGHT_VISION, 3600, 0));
    public static final DeferredItem<Item> CASCARA_TEA = ITEMS.register("cascara_tea", () -> new Treat(drinkProps(1, () -> Items.GLASS_BOTTLE), true, false, 0, 0,
            "A light tea of coffee-cherry skins.").with(MobEffects.DIG_SPEED, 1200, 0)
            .fine(MobEffects.REGENERATION, 120, 0).master(MobEffects.LUCK, 6000, 0));
    public static final DeferredItem<Item> CAFE_DE_OLLA = ITEMS.register("cafe_de_olla", () -> drinkT(3, 6000, "Mexican: coffee with cinnamon and brown sugar, cooked in a clay pot.").with(ModEffects.COMFORT, 3600, 0)
            .fine(MobEffects.FIRE_RESISTANCE, 2400, 0).master(MobEffects.ABSORPTION, 2400, 0));
    public static final DeferredItem<Item> EGG_COFFEE = ITEMS.register("egg_coffee", () -> drinkT(4, 4800, "Vietnamese (cà phê trứng): whipped egg yolk and sugar on coffee.").with(ModEffects.NOURISHMENT, 3600, 0)
            .fine(MobEffects.SATURATION, 4, 0).master(MobEffects.HEALTH_BOOST, 2400, 0));
    public static final DeferredItem<Item> CAFE_BOMBON = ITEMS.register("cafe_bombon", () -> drinkT(3, 2400, "Spanish: espresso on sweet condensed milk. A short, strong lift.").with(MobEffects.DIG_SPEED, 900, 1)
            .fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(MobEffects.DAMAGE_BOOST, 1200, 0));
    public static final DeferredItem<Item> DALGONA = ITEMS.register("dalgona_coffee", () -> drinkT(2, 4800, "Whipped coffee on cold milk.").with(MobEffects.MOVEMENT_SPEED, 1200, 0)
            .fine(MobEffects.JUMP, 1200, 0).master(CafeEffects.OMEN_HORSESHOE, 2400, 0));
    public static final DeferredItem<Item> MOCHA = ITEMS.register("mocha", () -> drinkT(3, 4800, "Coffee, chocolate and milk.").with(MobEffects.REGENERATION, 120, 0)
            .fine(MobEffects.ABSORPTION, 1200, 0).master(MobEffects.REGENERATION, 400, 1));

    // ------------------------------------------------------------------ brew.4: five more coffees, all from the Cooking Pot
    public static final DeferredItem<Item> PUMPKIN_SPICE_LATTE = ITEMS.register("pumpkin_spice_latte", () -> drinkT(4, 4800,
            "Coffee, pumpkin, cinnamon and steamed milk: autumn in a mug.").with(ModEffects.COMFORT, 3600, 0)
            .fine(MobEffects.REGENERATION, 200, 0).master(MobEffects.ABSORPTION, 2400, 0));
    public static final DeferredItem<Item> GREEK_FRAPPE = ITEMS.register("greek_frappe", () -> drinkT(2, 3600,
            "Greek: espresso shaken with sugar and ice into a cold foam. Keeps you cool.").with(MobEffects.FIRE_RESISTANCE, 1200, 0)
            .fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(MobEffects.WATER_BREATHING, 2400, 0));
    public static final DeferredItem<Item> CAFE_CUBANO = ITEMS.register("cafe_cubano", () -> drinkT(2, 3000,
            "Cuban: espresso whipped with sugar into a sweet crema (the espumita). Short and fierce.").with(MobEffects.DIG_SPEED, 900, 1)
            .fine(MobEffects.JUMP, 1200, 0).master(MobEffects.MOVEMENT_SPEED, 1200, 1));
    public static final DeferredItem<Item> YUANYANG = ITEMS.register("yuanyang", () -> drinkT(3, 4800,
            "Hong Kong: coffee and milk tea in one glass, the two birds of a pair.").with(MobEffects.MOVEMENT_SPEED, 1200, 0)
            .with(MobEffects.DIG_SPEED, 1200, 0).fine(ModEffects.NOURISHMENT, 2400, 0).master(CafeEffects.OMEN_FISH, 2400, 0));
    public static final DeferredItem<Item> ESPRESSO_ROMANO = ITEMS.register("espresso_romano", () -> drinkT(1, 3600,
            "Espresso with a twist of lemon: settles the stomach (cures poison).").with(MobEffects.REGENERATION, 160, 0)
            .fine(MobEffects.SATURATION, 4, 0).master(MobEffects.HEALTH_BOOST, 2400, 0)
            .then(p -> p.removeEffect(MobEffects.POISON)));

    // ------------------------------------------------------------------ magic coffees (CM1-CM7), from the Alchemist Cauldron
    public static final DeferredItem<Item> ARCANE_ESPRESSO = ITEMS.register("arcane_espresso", () -> magic(2400, 0,
            "Espresso and Arcane Essence from the Alchemist Cauldron: mana comes back faster.").with(CafeEffects.ARCANE_FOCUS, 3600, 0)
            .fine(CafeEffects.OMEN_BIRD, 1200, 0).master(CafeEffects.OMEN_FISH, 2400, 0));
    public static final DeferredItem<Item> MANA_MOCHA = ITEMS.register("mana_mocha", () -> magic(2400, 80, "Arcane Espresso with cocoa: mana at once.")
            .fine(CafeEffects.ARCANE_FOCUS, 1200, 0).master(MobEffects.REGENERATION, 300, 0));
    public static final DeferredItem<Item> RISTRETTO_ELIXIR = ITEMS.register("ristretto_elixir", () -> magic(0, 0,
            "A very short, very strong shot: shorter cooldowns for two minutes. Then the Jitters.").with(CafeEffects.RISTRETTO_RUSH, 2400, 0)
            .smooth().fine(CafeEffects.OMEN_BIRD, 1200, 0).master(MobEffects.MOVEMENT_SPEED, 2400, 0));
    public static final DeferredItem<Item> COLD_BREW_OF_FOCUS = ITEMS.register("cold_brew_of_focus", () -> magic(3600, 0,
            "Slow, cold and clear: Ice and Glacial spell power for five minutes.").with(CafeEffects.COLD_FOCUS, 6000, 0)
            .fine(MobEffects.DAMAGE_RESISTANCE, 1200, 0).master(CafeEffects.OMEN_CROWN, 2400, 0));
    public static final DeferredItem<Item> COSMIC_LATTE = ITEMS.register("cosmic_latte", () -> magic(3600, 0,
            "\"Cosmic latte\": the average colour of the universe. Her Astral spells (and Ender spells) grow stronger for five minutes.").with(CafeEffects.COSMIC_FOCUS, 6000, 0)
            .fine(MobEffects.SLOW_FALLING, 1200, 0).fine(MobEffects.NIGHT_VISION, 3600, 0).master(CafeEffects.OMEN_CROWN, 2400, 0));
    /** brew.2: his coffee. Arcane Espresso with caramel: spell power, mana back faster, quicker casting. */
    public static final DeferredItem<Item> CARAMEL_MAGIC_LATTE = ITEMS.register("caramel_magic_latte", () -> magic(4800, 60,
            "Arcane Espresso, steamed milk and dark caramel: all your spells a little stronger, mana back faster, casting a little quicker.")
            .with(CafeEffects.CARAMEL_FOCUS, 6000, 0).fine(MobEffects.ABSORPTION, 1200, 0).master(CafeEffects.OMEN_BIRD, 3600, 0));
    // ------------------------------------------------------------------ brew.9: the grand magic menu (his "more magical ones")
    // Brewed at the Arcane Cooking Pot, at Iron's Alchemist Cauldron, or by a Barista penguin at either.
    public static final DeferredItem<Item> CINDER_ROAST = ITEMS.register("cinder_roast", () -> magic(3600, 20,
            "Dark roast stirred with Cinder Essence until it glows: your Fire spells grow stronger for five minutes.")
            .with(CafeEffects.CINDER_FOCUS, 6000, 0).fine(MobEffects.FIRE_RESISTANCE, 2400, 0).master(CafeEffects.OMEN_CROWN, 2400, 0));
    public static final DeferredItem<Item> THUNDERHEAD_SHOT = ITEMS.register("thunderhead_shot", () -> magic(3600, 20,
            "A storm in a shot glass: your Lightning spells grow stronger, and you keep your speed while casting.")
            .with(CafeEffects.STORM_FOCUS, 6000, 0).fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(CafeEffects.OMEN_BIRD, 2400, 0));
    public static final DeferredItem<Item> SANCTIFIED_MACCHIATO = ITEMS.register("sanctified_macchiato", () -> magic(3600, 30,
            "Arcane Espresso marked with a spot of golden foam: your Holy spells grow stronger, and wounds close a little.")
            .with(CafeEffects.HOLY_FOCUS, 6000, 0).with(MobEffects.REGENERATION, 160, 0).fine(MobEffects.ABSORPTION, 2400, 0).master(MobEffects.HEALTH_BOOST, 2400, 0));
    public static final DeferredItem<Item> BLOODMOON_RISTRETTO = ITEMS.register("bloodmoon_ristretto", () -> magic(2400, 20,
            "Red as a blood moon, dark as the night under it: your Blood spells grow stronger.")
            .with(CafeEffects.BLOOD_FOCUS, 6000, 0).fine(MobEffects.DAMAGE_BOOST, 1200, 0).master(MobEffects.ABSORPTION, 2400, 1));
    public static final DeferredItem<Item> EVOKERS_CORTADO = ITEMS.register("evokers_cortado", () -> magic(3600, 30,
            "The evokers' own cup, cut with steamed milk: Evocation spells grow stronger, and so do the things you summon.")
            .with(CafeEffects.EVOKER_FOCUS, 6000, 0).fine(MobEffects.LUCK, 6000, 0).master(CafeEffects.OMEN_FISH, 2400, 0));
    public static final DeferredItem<Item> WILDWOOD_MOCHA = ITEMS.register("wildwood_mocha", () -> magic(3600, 30,
            "Cocoa, glow berries and moss-green foam: your Nature spells grow stronger, and you mend slowly.")
            .with(CafeEffects.WILD_FOCUS, 6000, 0).with(MobEffects.REGENERATION, 200, 0).fine(MobEffects.JUMP, 1200, 0).master(MobEffects.LUCK, 6000, 0));
    public static final DeferredItem<Item> ABYSSAL_BLACK_BREW = ITEMS.register("abyssal_black_brew", () -> magic(2400, 40,
            "Blacker than the deepest cave, it glimmers when you look away: your Eldritch spells grow stronger, and you see in the dark.")
            .with(CafeEffects.ABYSS_FOCUS, 6000, 0).with(MobEffects.NIGHT_VISION, 6000, 0).fine(CafeEffects.ARCANE_FOCUS, 2400, 0).master(CafeEffects.OMEN_FISH, 3600, 0));
    /** brew.9: his frost cup ("frost is my thing"): Cold Brew of Focus whipped over packed ice. */
    public static final DeferredItem<Item> FROSTPEAK_FRAPPE = ITEMS.register("frostpeak_frappe", () -> magic(4800, 40,
            "The Frostpeak Lodge's own: Cold Brew of Focus whipped over packed ice and snow, with a penguin drawn in the foam. Ice (and Glacial) spells much stronger, and the cold can't touch you.")
            .with(CafeEffects.COLD_FOCUS, 9600, 1).with(MobEffects.DAMAGE_RESISTANCE, 2400, 0).with(CafeEffects.ARCANE_FOCUS, 4800, 0)
            .fine(MobEffects.SLOW_FALLING, 1200, 0).master(CafeEffects.OMEN_CROWN, 3600, 0));
    public static final DeferredItem<Item> MOONLIT_MANA_LATTE = ITEMS.register("moonlit_mana_latte", () -> magic(3600, 100,
            "Silver foam and amethyst sugar under the moon: a mouthful of mana at once, and a deeper pool for five minutes.")
            .with(CafeEffects.MOONLIT_FOCUS, 6000, 0).fine(MobEffects.NIGHT_VISION, 3600, 0).master(CafeEffects.OMEN_BIRD, 2400, 0));
    public static final DeferredItem<Item> ARCHMAGES_LATTE = ITEMS.register("archmages_latte", () -> magic(4800, 80,
            "The Caramel Magic Latte, finished with Arcane Essence and amethyst sugar: every school of magic stronger, quicker to cast and quicker to come back.")
            .with(CafeEffects.ARCHMAGE_FOCUS, 4800, 0).fine(MobEffects.ABSORPTION, 1200, 0).master(CafeEffects.OMEN_CROWN, 3600, 0));
    // brew.9, second ten (his "i also want 10 more magical coffees")
    public static final DeferredItem<Item> PHOENIX_FLAT_WHITE = ITEMS.register("phoenix_flat_white", () -> magic(3600, 40,
            "Cinder Roast reborn in golden milk: fire can't hurt you, and your wounds close fast.")
            .with(MobEffects.FIRE_RESISTANCE, 6000, 0).with(MobEffects.REGENERATION, 300, 1)
            .fine(MobEffects.ABSORPTION, 2400, 1).master(MobEffects.HEALTH_BOOST, 3600, 1));
    public static final DeferredItem<Item> STARFALL_CAPPUCCINO = ITEMS.register("starfall_cappuccino", () -> magic(3600, 40,
            "Foam dusted with crushed Eye of Ender, like stars falling: Ender spells stronger, you drift down softly and see in the dark.")
            .with(CafeEffects.COSMIC_FOCUS, 6000, 0).with(MobEffects.SLOW_FALLING, 2400, 0)
            .fine(MobEffects.NIGHT_VISION, 6000, 0).master(CafeEffects.OMEN_CROWN, 2400, 0));
    public static final DeferredItem<Item> SPELLWEAVERS_MOCHA = ITEMS.register("spellweavers_mocha", () -> magic(3600, 60,
            "Mana Mocha with a second thread of Arcane Essence: your spells cast much quicker, and mana comes back faster.")
            .with(CafeEffects.SPELLWEAVER_FOCUS, 6000, 0).fine(CafeEffects.OMEN_BIRD, 2400, 0).master(CafeEffects.OMEN_FISH, 3600, 0));
    public static final DeferredItem<Item> RUNIC_COLD_FOAM = ITEMS.register("runic_cold_foam", () -> magic(3600, 20,
            "Lapis-blue cold foam with a rune drawn in it: enemy spells hurt you less, and so do blows.")
            .with(CafeEffects.RUNEGUARD, 6000, 0).with(MobEffects.DAMAGE_RESISTANCE, 2400, 0)
            .fine(MobEffects.ABSORPTION, 2400, 0).master(CafeEffects.RUNEGUARD, 6000, 2));
    public static final DeferredItem<Item> SHADOWSTEP_BREW = ITEMS.register("shadowstep_brew", () -> magic(2400, 30,
            "Brewed in the dark with a phantom's wing: for a minute nobody sees you, and you move like a shadow.")
            .with(MobEffects.INVISIBILITY, 1200, 0).with(MobEffects.MOVEMENT_SPEED, 2400, 1)
            .fine(MobEffects.NIGHT_VISION, 6000, 0).master(CafeEffects.ABYSS_FOCUS, 3600, 0));
    public static final DeferredItem<Item> WYRMFIRE_ESPRESSO = ITEMS.register("wyrmfire_espresso", () -> magic(3600, 40,
            "Cinder Roast and dragon's breath, with a crackle of lightning: Fire and Lightning spells both stronger, and your blows too.")
            .with(CafeEffects.WYRMFIRE, 6000, 0).with(MobEffects.DAMAGE_BOOST, 1200, 0)
            .fine(MobEffects.FIRE_RESISTANCE, 3600, 0).master(CafeEffects.OMEN_CROWN, 3600, 0));
    public static final DeferredItem<Item> FAIRY_RING_FRAPPE = ITEMS.register("fairy_ring_frappe", () -> magic(3600, 30,
            "Iced, pink and sweet as a fairy ring of petals: luck finds you, your hands are quick, Nature spells a little stronger.")
            .with(MobEffects.LUCK, 6000, 0).with(MobEffects.DIG_SPEED, 2400, 1).with(CafeEffects.WILD_FOCUS, 3600, 0)
            .fine(MobEffects.JUMP, 2400, 1).master(CafeEffects.OMEN_HORSESHOE, 3600, 0));
    public static final DeferredItem<Item> GOLEMS_GRIND = ITEMS.register("golems_grind", () -> magic(4800, 0,
            "Ground so strong it rings like iron: hard to knock back, harder to hurt.")
            .with(CafeEffects.GOLEM_GRIT, 6000, 0).with(MobEffects.DAMAGE_RESISTANCE, 2400, 0)
            .fine(MobEffects.ABSORPTION, 2400, 1).master(MobEffects.DAMAGE_RESISTANCE, 2400, 1));
    public static final DeferredItem<Item> SIRENS_SEA_SALT_LATTE = ITEMS.register("sirens_sea_salt_latte", () -> magic(3600, 30,
            "Sea-salt foam and prismarine, the sirens' song in a cup: breathe underwater and swim like a dolphin.")
            .with(MobEffects.WATER_BREATHING, 6000, 0).with(MobEffects.DOLPHINS_GRACE, 2400, 0)
            .fine(MobEffects.CONDUIT_POWER, 2400, 0).master(MobEffects.NIGHT_VISION, 6000, 0));
    public static final DeferredItem<Item> CHRONOMANCERS_COLD_BREW = ITEMS.register("chronomancers_cold_brew", () -> magic(3600, 30,
            "Steeped for exactly one turn of the clock: your spells come back much sooner.")
            .with(CafeEffects.CHRONO_FOCUS, 6000, 0).fine(MobEffects.MOVEMENT_SPEED, 2400, 0).master(CafeEffects.OMEN_BIRD, 3600, 0));
    /** brew.3: her cup (his "make my wife's drink a cosmic London fog, the tea"). Earl Grey, steamed milk and vanilla with
     *  a pinch of stardust: her Astral spells +30% (Cosmic Focus, as the Cosmic Latte), mana back faster, and being tea it
     *  never brings the Jitters. */
    public static final DeferredItem<Item> COSMIC_LONDON_FOG = ITEMS.register("cosmic_london_fog", () -> new Treat(
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).craftRemainder(Items.GLASS_BOTTLE)
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()),
            true, false, 0, 60,
            "For you mi reina, made with love",
            "Earl Grey, steamed vanilla milk and a pinch of stardust, under a cloud of foam: your Astral (and Ender) spells grow stronger, mana comes back faster.",
            "A tea: it never brings the Jitters.")
            .with(CafeEffects.COSMIC_FOCUS, 6000, 0).with(CafeEffects.ARCANE_FOCUS, 4800, 0)
            .fine(MobEffects.SLOW_FALLING, 1200, 0).fine(MobEffects.NIGHT_VISION, 3600, 0).master(CafeEffects.OMEN_CROWN, 3600, 0));
    // ------------------------------------------------------------------ teas for her (his "more tea recipes for my wife")
    // Like her London Fog: teas, so never the Jitters and no Perked Up; each a little less than her Fog, so it stays her best.
    /** Masala chai in a clay kulhad: warms her through (Comfort), mana back faster. */
    public static final DeferredItem<Item> STARLIT_CHAI = ITEMS.register("starlit_chai", () -> tea(3, 40,
            "Masala chai for cold nights, mi amor: tea simmered with ginger, cinnamon and black pepper in sweet milk. It warms you through, and your mana comes back faster.",
            "A tea: it never brings the Jitters.")
            .with(ModEffects.COMFORT, 3600, 0).with(CafeEffects.ARCANE_FOCUS, 2400, 0)
            .fine(MobEffects.REGENERATION, 200, 0).master(MobEffects.ABSORPTION, 2400, 0));
    /** Matcha latte, green as the northern lights: a calm, clear head (mana back faster, quicker digging). */
    public static final DeferredItem<Item> AURORA_MATCHA_LATTE = ITEMS.register("aurora_matcha_latte", () -> tea(2, 40,
            "For you, mi diosa: green tea whisked to a froth over steamed milk, green as the northern lights. A calm, clear head for you, quicker digging, mana back faster.",
            "A tea: it never brings the Jitters.")
            .with(CafeEffects.ARCANE_FOCUS, 3600, 0).with(MobEffects.DIG_SPEED, 2400, 0)
            .fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(CafeEffects.OMEN_BIRD, 2400, 0));
    /** Rose and lychee tea, pink as a nebula: a soft shield (Absorption) and a gentle mend. */
    public static final DeferredItem<Item> NEBULA_ROSE_TEA = ITEMS.register("nebula_rose_tea", () -> tea(2, 30,
            "A rose for you, mi reina",
            "Rose petals and lychee steeped with tea, pink as a nebula: a soft shield around you and a gentle mend.",
            "A tea: it never brings the Jitters.")
            .with(MobEffects.ABSORPTION, 2400, 0).with(MobEffects.REGENERATION, 120, 0)
            .fine(MobEffects.LUCK, 6000, 0).master(MobEffects.HEALTH_BOOST, 2400, 0));
    /** Iced butterfly pea tea (the blue flower: a cornflower here) that lemon turns violet: Cosmic Focus for a shorter
     *  while than her Fog, and night vision. */
    public static final DeferredItem<Item> TWILIGHT_BUTTERFLY_PEA_TEA = ITEMS.register("twilight_butterfly_pea_tea", () -> tea(1, 40,
            "Blue as the evening sky until the lemon turns it violet, like the stars coming out for you, mi esposa: your Astral (and Ender) spells grow stronger, and you see in the dark.",
            "A tea: it never brings the Jitters.")
            .with(CafeEffects.COSMIC_FOCUS, 3600, 0).with(MobEffects.NIGHT_VISION, 3600, 0)
            .fine(MobEffects.SLOW_FALLING, 1200, 0).master(CafeEffects.OMEN_CROWN, 2400, 0));
    public static final DeferredItem<Item> ESPRESSO_INK = ITEMS.register("espresso_ink", () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)) {
        @Override public void appendHoverText(ItemStack s, Item.TooltipContext c, List<Component> t, net.minecraft.world.item.TooltipFlag f) {
            t.add(Component.literal("Craft it with a spell scroll: the scroll casts faster.").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });

    /** CM8: the Barista's Grimoire. Coffee slots for the Brew Bar spells to come; mana and cast speed now. */
    public static final DeferredItem<Item> BARISTAS_GRIMOIRE = ITEMS.register("baristas_grimoire", () -> new SpellBook(10, new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
            .withAttribute(CafeEffects.attr("irons_spellbooks:mana_regen"), 0.15)
            .withAttribute(CafeEffects.attr("irons_spellbooks:cast_time_reduction"), 0.10)
            .withAttribute(CafeEffects.attr("irons_spellbooks:max_mana"), 100));

    // ------------------------------------------------------------------ food (CD5, CD6, CP8, CX3)
    public static final DeferredItem<Item> TIRAMISU_SLICE = ITEMS.register("tiramisu_slice", () -> new Treat(bowlFood(6, 0.7F), false, false, 0, 40,
            "\"Tiramisù\": pick me up. A miner's breakfast, and a caster's.").with(ModEffects.NOURISHMENT, 6000, 0).with(MobEffects.DIG_SPEED, 6000, 0));
    public static final DeferredItem<Item> COFFEE_GLAZED_HAM = ITEMS.register("coffee_glazed_ham", () -> new Treat(bowlFood(10, 0.8F), false, false, 0, 0,
            "Smoked ham under a dark coffee glaze.").with(CafeEffects.PERKED_UP, 2400, 0).with(ModEffects.NOURISHMENT, 4800, 0));
    public static final DeferredItem<Item> COFFEE_RUBBED_STEAK = ITEMS.register("coffee_rubbed_steak", () -> new Treat(food(9, 0.8F), false, false, 0, 0,
            "Steak with a dark-roast crust.").with(CafeEffects.PERKED_UP, 1200, 0));
    public static final DeferredItem<Item> MOCHA_PANCAKES = ITEMS.register("mocha_pancakes", () -> new Treat(food(7, 0.6F), false, false, 0, 0,
            "A stack of chocolate-coffee pancakes.").with(CafeEffects.PERKED_UP, 1200, 0));
    public static final DeferredItem<Item> ESPRESSO_BROWNIE = ITEMS.register("espresso_brownie", () -> new Treat(food(4, 0.4F), false, false, 0, 0,
            "Fudgy, with a shot of espresso in it.").with(CafeEffects.PERKED_UP, 600, 0));
    public static final DeferredItem<Item> COFFEE_CAKE_SLICE = ITEMS.register("coffee_cake_slice", () -> new Treat(food(3, 0.3F), false, false, 0, 0,
            "A slice of coffee cake.").with(CafeEffects.PERKED_UP, 600, 0));
    public static final DeferredItem<Item> PENGUIN_AFFOGATO = ITEMS.register("penguin_affogato", () -> new Treat(bowlFood(5, 0.6F), false, true, 3600, 0,
            "Ice cream with a hot espresso poured over it, the way the penguins make it.")
            .with(MobEffects.FIRE_RESISTANCE, 1200, 0).with(MobEffects.REGENERATION, 200, 0).with(CafeEffects.COLD_FOCUS, 1200, 0)
            .fine(MobEffects.MOVEMENT_SPEED, 1200, 0).master(MobEffects.DOLPHINS_GRACE, 1200, 0));

    // ------------------------------------------------------------------ blocks
    public static final DeferredBlock<Brewer> MOKA_POT = BLOCKS.register("moka_pot", () -> new Brewer(Brewer.Kind.MOKA,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1F).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<Brewer> CEZVE = BLOCKS.register("cezve", () -> new Brewer(Brewer.Kind.CEZVE,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1F).sound(SoundType.COPPER).noOcclusion()));
    public static final DeferredBlock<CafeTable> CAFE_TABLE = BLOCKS.register("penguin_cafe_table", () -> new CafeTable(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<FeastBlock> TIRAMISU = BLOCKS.register("tiramisu", () -> new FeastBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.5F).sound(SoundType.WOOL).noOcclusion(), TIRAMISU_SLICE, false));
    public static final DeferredBlock<FeastBlock> GLAZED_HAM = BLOCKS.register("coffee_glazed_ham_block", () -> new FeastBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.8F).sound(SoundType.WOOD).noOcclusion(), COFFEE_GLAZED_HAM, true));
    public static final DeferredBlock<PieBlock> COFFEE_CAKE = BLOCKS.register("coffee_cake", () -> new PieBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.5F).sound(SoundType.WOOL), COFFEE_CAKE_SLICE));
    static {
        ITEMS.register("moka_pot", () -> new BlockItem(MOKA_POT.get(), new Item.Properties()));
        ITEMS.register("cezve", () -> new BlockItem(CEZVE.get(), new Item.Properties()));
        ITEMS.register("penguin_cafe_table", () -> new BlockItem(CAFE_TABLE.get(), new Item.Properties()));
        ITEMS.register("tiramisu", () -> new BlockItem(TIRAMISU.get(), new Item.Properties().stacksTo(1)));
        ITEMS.register("coffee_glazed_ham_block", () -> new BlockItem(GLAZED_HAM.get(), new Item.Properties().stacksTo(1)));
        ITEMS.register("coffee_cake", () -> new BlockItem(COFFEE_CAKE.get(), new Item.Properties()));
    }
    public static final Supplier<BlockEntityType<Brewer.Tile>> BREWER_TILE = TILES.register("brewer",
            () -> BlockEntityType.Builder.of(Brewer.Tile::new, MOKA_POT.get(), CEZVE.get()).build(null));
    public static final Supplier<BlockEntityType<CafeTable.Tile>> CAFE_TILE = TILES.register("penguin_cafe_table",
            () -> BlockEntityType.Builder.of(CafeTable.Tile::new, CAFE_TABLE.get()).build(null));

    static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.literal("Penguin Café")).icon(() -> new ItemStack(MOKA_ESPRESSO.get()))
            .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());

    public PenguinCafe(IEventBus bus) {
        ITEMS.register(bus);
        BLOCKS.register(bus);
        TILES.register(bus);
        TABS.register(bus);
        CafeEffects.EFFECTS.register(bus);
        CafeRecipes.SERIALIZERS.register(bus);
        CafeRecipes.TYPES.register(bus);
        CafeFluids.TYPES.register(bus);
        CafeFluids.FLUIDS.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e) ->
                e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, CAFE_TILE.get(), (be, side) -> be.cups));
    }

    // ------------------------------------------------------------------ helpers
    private static DeferredItem<Item> plain(String name, String line) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()) {
            @Override public void appendHoverText(ItemStack s, Item.TooltipContext c, List<Component> t, net.minecraft.world.item.TooltipFlag f) {
                t.add(Component.literal(line).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    static Item.Properties drinkProps(int nutrition, Supplier<Item> back) {
        return new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.3F).alwaysEdible().usingConvertsTo(back.get()).build());
    }

    private static Treat drinkT(int nutrition, int perk, String line) { return new Treat(drinkProps(nutrition, () -> Items.GLASS_BOTTLE), true, true, perk, 0, line); }

    private static DeferredItem<Item> drink(String name, int nutrition, int perk, Object unused, String line) {
        return ITEMS.register(name, () -> drinkT(nutrition, perk, line));
    }

    private static Treat magic(int perk, float mana, String line) {
        Item.Properties p = new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).craftRemainder(Items.GLASS_BOTTLE)
                .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build());
        Treat t = new Treat(p, true, true, perk, mana, line);
        return t;
    }

    /** Her teas: a glass back, uncommon like her London Fog, never a coffee (no Perked Up, no Jitters). */
    private static Treat tea(int nutrition, float mana, String... lines) {
        Item.Properties p = new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).craftRemainder(Items.GLASS_BOTTLE)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.3F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build());
        return new Treat(p, true, false, 0, mana, lines);
    }

    private static Item.Properties food(int n, float sat) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(n).saturationModifier(sat).build());
    }

    private static Item.Properties bowlFood(int n, float sat) {
        return new Item.Properties().stacksTo(16).craftRemainder(Items.BOWL)
                .food(new FoodProperties.Builder().nutrition(n).saturationModifier(sat).usingConvertsTo(Items.BOWL).build());
    }

    static MobEffectInstance fx(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> e, int t) { return new MobEffectInstance(e, t, 0); }
    static Block block(String id) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)); }
}
