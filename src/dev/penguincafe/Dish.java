package dev.penguincafe;

import static dev.penguincafe.Powers.at;
import static dev.penguincafe.Powers.foes;
import static dev.penguincafe.Powers.friends;
import static dev.penguincafe.Powers.give;
import static dev.penguincafe.Powers.hit;
import static dev.penguincafe.Powers.mana;
import static dev.penguincafe.Powers.now;
import static dev.penguincafe.Powers.push;
import static dev.penguincafe.Powers.ring;
import static dev.penguincafe.Powers.sound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * brew.10 (his "expand the penguin chef, he should also have good, fine and masterworks for the irons spellbooks
 * delights food"): a dish a penguin Chef cooked (Penguin Pals polish.19 stamps penguincafe_quality on the Delights
 * dishes of farmers_spell) is better to eat, whatever mod the food comes from:
 * <ul>
 * <li>Good: +1 food; the dish's own good effects last 25% longer.</li>
 * <li>Fine: +2 food; its effects last 50% longer; Regeneration I for 10 s and a tenth of your mana back.</li>
 * <li>Masterwork: +3 food; its effects last 75% longer and are one level stronger; the café's Masterwork boons
 *     (cleanse, Inspired, 4 hearts, a quarter of your mana, its effects shared at half length within 8 blocks) and the
 *     dish's own Masterwork power.</li>
 * </ul>
 * The dish's effects are found by comparing your effects just before the last bite with those right after it, so it
 * works for every Delights dish without knowing how each one is made.
 */
@EventBusSubscriber(modid = PenguinCafe.ID)
final class Dish {
    private Dish() { }

    static final double SHARE_RANGE = Treat.SHARE_RANGE;
    static final Map<String, Powers.Power> ALL = new HashMap<>();
    static Powers.Power of(ItemStack s) {
        var k = BuiltInRegistries.ITEM.getKey(s.getItem());
        return k.getNamespace().equals("farmers_spell") ? ALL.get(k.getPath()) : null;
    }

    /** A penguin's dish, not one of the café's own drinks (those do all this themselves). */
    static boolean applies(ItemStack s) { return !s.isEmpty() && !(s.getItem() instanceof Treat) && Treat.quality(s) > 0; }

    // ------------------------------------------------------------------ eating
    private static final Map<UUID, Map<Holder<MobEffect>, int[]>> BEFORE = new HashMap<>();

    private static void snap(ServerPlayer p) {
        Map<Holder<MobEffect>, int[]> m = new HashMap<>();
        for (MobEffectInstance i : p.getActiveEffects()) m.put(i.getEffect(), new int[]{i.getAmplifier(), i.getDuration()});
        BEFORE.put(p.getUUID(), m);
    }

    @SubscribeEvent static void start(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof ServerPlayer p && applies(e.getItem())) snap(p);
    }
    @SubscribeEvent static void tick(LivingEntityUseItemEvent.Tick e) {
        if (e.getDuration() <= 2 && e.getEntity() instanceof ServerPlayer p && applies(e.getItem())) snap(p);
    }

    @SubscribeEvent static void finish(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !applies(e.getItem())) return;
        ItemStack s = e.getItem();
        int q = Treat.quality(s);
        Map<Holder<MobEffect>, int[]> was = BEFORE.remove(p.getUUID());
        if (was == null) was = Map.of();
        double longer = 1 + 0.25 * q;
        int stronger = q >= 3 ? 1 : 0;
        List<MobEffectInstance> fromDish = new ArrayList<>();
        for (MobEffectInstance i : List.copyOf(p.getActiveEffects())) {
            if (!i.getEffect().value().isBeneficial()) continue;
            int[] b = was.get(i.getEffect());
            boolean fresh = b == null || i.getAmplifier() > b[0] || (!i.isInfiniteDuration() && i.getDuration() > b[1] + 10);
            if (!fresh) continue;
            int dur = i.isInfiniteDuration() ? i.getDuration() : (int) Math.round(i.getDuration() * longer);
            MobEffectInstance better = new MobEffectInstance(i.getEffect(), dur, i.getAmplifier() + stronger, i.isAmbient(), i.isVisible(), i.showIcon());
            p.addEffect(better);
            fromDish.add(better);
        }
        p.getFoodData().eat(q, 0.1F * q);
        var max = CafeEffects.attr("irons_spellbooks:max_mana");
        double pool = p.getAttributes().hasAttribute(max) ? p.getAttributeValue(max) : 100;
        if (q >= 2) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, false, false, true));
            Mana.add(p, (float) (pool * 0.10));
        }
        if (q >= 3) {
            for (MobEffectInstance i : List.copyOf(p.getActiveEffects()))
                if (!i.getEffect().value().isBeneficial()) p.removeEffect(i.getEffect());
            p.addEffect(new MobEffectInstance(CafeEffects.INSPIRED, (int) Math.round(6000 * Treat.POTENCY), 0, false, false, true));
            p.heal(8);
            Mana.add(p, (float) (pool * 0.25));
            if (!fromDish.isEmpty()) for (ServerPlayer o : friends(p, SHARE_RANGE)) {
                if (o == p) continue;
                for (MobEffectInstance i : fromDish)
                    o.addEffect(new MobEffectInstance(i.getEffect(), i.isInfiniteDuration() ? 1200 : i.getDuration() / 2, i.getAmplifier(), false, false, true));
                o.displayClientMessage(Component.literal(p.getName().getString() + " shares a Masterwork dish with you.").withStyle(ChatFormatting.GOLD), true);
            }
            Powers.Power pw = of(s);
            if (pw != null) {
                pw.use().accept(p);
                p.displayClientMessage(Component.literal("Masterwork power: " + pw.name() + "!").withStyle(ChatFormatting.GOLD), true);
            }
            ServerLevel w = p.serverLevel();
            w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 0.9, p.getZ(), 8, 0.35, 0.25, 0.35, 0.02);
            w.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.6F);
        }
        PenguinCafe.LOG.info("[PCTEST] {} ate a {} {} ({} effects raised)", p.getName().getString(), Treat.QUALITY[q], s.getHoverName().getString(), fromDish.size());
    }

    // ------------------------------------------------------------------ tooltip
    @SubscribeEvent static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        List<Component> t = e.getToolTip();
        if (s.isEmpty() || s.getItem() instanceof Treat || t.isEmpty()) return;
        int q = Treat.quality(s);
        Powers.Power pw = of(s);
        if (q <= 0) {
            if (pw != null) t.add(Component.literal("A penguin Chef's Masterwork: " + pw.name()).withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        t.set(0, t.get(0).copy().withStyle(Treat.TIER[q]));
        String who = Treat.brewer(s);
        List<Component> add = new ArrayList<>();
        add.add(Component.literal("★".repeat(q)).withStyle(ChatFormatting.GOLD)
                .append(Component.literal("☆".repeat(3 - q)).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + Treat.QUALITY[q] + " dish" + (who.isEmpty() ? "" : " by " + who)).withStyle(Treat.TIER[q])));
        add.add(Component.literal("Its good effects last " + (25 * q) + "% longer" + (q >= 3 ? " and are one level stronger" : "") + "; +" + q + " food").withStyle(ChatFormatting.YELLOW));
        add.add(Component.literal("Fine: Regeneration I for 10 s, a tenth of your mana back").withStyle(q >= 2 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
        ChatFormatting mw = q >= 3 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY;
        add.add(Component.literal("Masterwork: Inspired, cleanses harmful effects, +4 hearts and a quarter of your mana").withStyle(mw));
        add.add(Component.literal("Masterwork: its effects shared with players within " + (int) SHARE_RANGE + " blocks").withStyle(mw));
        if (pw != null) add.add(Component.literal("Masterwork power, " + pw.name() + ": " + pw.text()).withStyle(q >= 3 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        t.addAll(Math.min(1, t.size()), add);
    }

    // ------------------------------------------------------------------ the powers, one per Delights dish
    private static void put(String id, String name, String text, Consumer<ServerPlayer> use) { ALL.put(id, new Powers.Power(name, text, use)); }
    private static void bolt(ServerPlayer p, LivingEntity e) {
        var b = EntityType.LIGHTNING_BOLT.create(p.serverLevel());
        if (b != null) { b.moveTo(e.position()); b.setVisualOnly(true); p.serverLevel().addFreshEntity(b); }
    }
    private static List<LivingEntity> nearest(ServerPlayer p, double r, int n) {
        List<LivingEntity> l = new ArrayList<>(foes(p, r));
        l.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return l.subList(0, Math.min(n, l.size()));
    }
    private static void lasting(ServerPlayer p, String key, int ticks) { p.getPersistentData().putLong(key, now(p) + ticks); }
    private static boolean on(ServerPlayer p, String key) { return p.getPersistentData().getLong(key) > now(p); }
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new org.joml.Vector3f(0.6F, 0.05F, 0.1F), 1F);
    private static final DustParticleOptions AMETHYST = new DustParticleOptions(new org.joml.Vector3f(0.7F, 0.45F, 0.95F), 1F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new org.joml.Vector3f(1F, 0.82F, 0.25F), 1F);

    static {
        // --- Arcane Cooking Pot dishes
        put("amethyst_mooncake", "Crystal Moon", "amethyst shards burst out: 8 damage to every hostile within 6 blocks, and Resistance II for 30 s", p -> {
            for (LivingEntity e : foes(p, 6)) { hit(p, e, 8); at(e, AMETHYST, 10); }
            give(p, MobEffects.DAMAGE_RESISTANCE, 600, 1); ring(p, AMETHYST, 2, 24); sound(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9F);
        });
        put("arcane_cocoa", "Mana Bloom", "half your mana at once, then much faster casting for a minute", p -> {
            mana(p, 0.5); give(p, CafeEffects.SPELLWEAVER_FOCUS, 1200, 1); ring(p, ParticleTypes.ENCHANT, 1.2, 20); sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1F);
        });
        put("blood_tofu", "Crimson Feast", "for a minute your blows heal you by a third of the damage they do", p -> {
            lasting(p, "penguincafe_lifesteal", 1200); at(p, BLOOD, 16); sound(p, SoundEvents.WARDEN_HEARTBEAT, 1.2F);
        });
        put("butter_potato", "Golden Bulwark", "Resistance I and 6 hearts of Absorption for 3 minutes", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 3600, 0); give(p, MobEffects.ABSORPTION, 3600, 2); at(p, GOLD, 14); sound(p, SoundEvents.ARMOR_EQUIP_GOLD.value(), 1F);
        });
        Consumer<ServerPlayer> merry = p -> {
            give(p, MobEffects.DAMAGE_BOOST, 3600, 0); give(p, MobEffects.MOVEMENT_SPEED, 3600, 0); give(p, MobEffects.LUCK, 3600, 0);
            ring(p, ParticleTypes.HAPPY_VILLAGER, 1, 12); sound(p, SoundEvents.VILLAGER_CELEBRATE, 1.2F);
        };
        put("butter_beer", "Merry Courage", "Strength, Speed and Luck for 3 minutes", merry);
        put("butterbeer", "Merry Courage", "Strength, Speed and Luck for 3 minutes", merry);
        put("ceric_cross_bun", "Holy Light", "the undead within 10 blocks burn and take 12 damage; players near you heal 4 hearts", p -> {
            for (LivingEntity e : foes(p, 10)) if (e.isInvertedHealAndHarm()) { hit(p, e, 12); e.igniteForSeconds(5); at(e, ParticleTypes.END_ROD, 10); }
            for (ServerPlayer o : friends(p, 8)) { o.heal(8); at(o, ParticleTypes.GLOW, 6); }
            sound(p, SoundEvents.BEACON_POWER_SELECT, 1.4F);
        });
        put("cinderous_hotpot", "Inner Furnace", "Fire Resistance for 5 minutes; for 2 minutes whatever hits you catches fire", p -> {
            give(p, MobEffects.FIRE_RESISTANCE, 6000, 0); lasting(p, "penguincafe_cinder", 2400); at(p, ParticleTypes.FLAME, 16); sound(p, SoundEvents.BLAZE_AMBIENT, 1F);
        });
        put("cleric_heart", "Second Heart", "4 more hearts for 5 minutes, and full health", p -> {
            give(p, MobEffects.HEALTH_BOOST, 6000, 1); p.setHealth(p.getMaxHealth()); at(p, ParticleTypes.HEART, 10); sound(p, SoundEvents.PLAYER_LEVELUP, 1.4F);
        });
        put("dragon_pizza", "Black Hole", "a black hole in front of you lifts every hostile within 12 blocks and crushes them for 10", p -> {
            Vec3 c = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
            for (LivingEntity e : foes(p, 12)) {
                e.setDeltaMovement(c.subtract(e.position()).scale(0.3).add(0, 0.5, 0)); e.hurtMarked = true;
                give(e, MobEffects.LEVITATION, 40, 0); hit(p, e, 10);
            }
            p.serverLevel().sendParticles(ParticleTypes.DRAGON_BREATH, c.x, c.y + 1, c.z, 80, 1, 1, 1, 0.05);
            p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1, c.z, 60, 0.6, 0.6, 0.6, 0.5);
            sound(p, SoundEvents.ENDER_DRAGON_GROWL, 1.2F);
        });
        put("eden_baked_apple", "Eden's Grace", "Regeneration III for 15 s and 8 hearts of Absorption for 2 minutes", p -> {
            give(p, MobEffects.REGENERATION, 300, 2); give(p, MobEffects.ABSORPTION, 2400, 3); at(p, GOLD, 14); sound(p, SoundEvents.PLAYER_LEVELUP, 1.6F);
        });
        put("energized_candy", "Sugar Spark", "Speed III and Haste II for a minute; lightning strikes the nearest hostile", p -> {
            give(p, MobEffects.MOVEMENT_SPEED, 1200, 2); give(p, MobEffects.DIG_SPEED, 1200, 1);
            for (LivingEntity e : nearest(p, 12, 1)) { bolt(p, e); hit(p, e, 10); }
            ring(p, ParticleTypes.ELECTRIC_SPARK, 1, 16);
        });
        put("energized_caramel", "Static Charge", "your next blow in the next minute calls down lightning for 10 more damage", p -> {
            lasting(p, "penguincafe_static", 1200); at(p, ParticleTypes.ELECTRIC_SPARK, 20); sound(p, SoundEvents.TRIDENT_THUNDER.value(), 1.8F);
        });
        put("evasion_milk", "Mirror Step", "the next 3 hits in the next minute miss you", p -> {
            lasting(p, "penguincafe_dodge", 1200); p.getPersistentData().putInt("penguincafe_dodges", 3);
            p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, .4, .6, .4, .05); sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1F);
        });
        put("fired_ice_egg", "Frost Yolk", "every hostile within 5 blocks is frozen stiff for 5 s", p -> {
            for (LivingEntity e : foes(p, 5)) { e.setTicksFrozen(Math.max(e.getTicksFrozen(), 300)); give(e, MobEffects.MOVEMENT_SLOWDOWN, 100, 3); at(e, ParticleTypes.SNOWFLAKE, 10); }
            ring(p, ParticleTypes.SNOWFLAKE, 2, 20); sound(p, SoundEvents.GLASS_BREAK, 1.2F);
        });
        put("foodgeist_cheese", "Bottomless Belly", "full hunger and saturation, and your hunger stays full for 5 minutes", p -> {
            p.getFoodData().eat(20, 1F); give(p, MobEffects.SATURATION, 6000, 0); at(p, ParticleTypes.HAPPY_VILLAGER, 10); sound(p, SoundEvents.PLAYER_BURP, 0.8F);
        });
        put("frosted_ice_cream_bucket", "Avalanche", "a snow avalanche: 8 damage to every hostile within 8 blocks, thrown back and slowed", p -> {
            for (LivingEntity e : foes(p, 8)) { hit(p, e, 8); push(p, e, 1.4, 0.5); give(e, MobEffects.MOVEMENT_SLOWDOWN, 200, 2); e.setTicksFrozen(Math.max(e.getTicksFrozen(), 200)); }
            ring(p, ParticleTypes.SNOWFLAKE, 3, 40); ring(p, ParticleTypes.ITEM_SNOWBALL, 2, 30); sound(p, SoundEvents.POWDER_SNOW_BREAK, 0.7F);
        });
        put("gilded_divine_sauce", "Divine Glaze", "cleanses every player within 8 blocks and gives them Resistance I for a minute", p -> {
            for (ServerPlayer o : friends(p, 8)) {
                for (MobEffectInstance i : List.copyOf(o.getActiveEffects())) if (!i.getEffect().value().isBeneficial()) o.removeEffect(i.getEffect());
                give(o, MobEffects.DAMAGE_RESISTANCE, 1200, 0); at(o, GOLD, 10);
            }
            sound(p, SoundEvents.BEACON_ACTIVATE, 1.6F);
        });
        put("glided_divine_ice_cream", "Halo", "Regeneration II for every player within 8 blocks for 45 s; the undead nearby are Weakened", p -> {
            for (ServerPlayer o : friends(p, 8)) { give(o, MobEffects.REGENERATION, 900, 1); at(o, ParticleTypes.GLOW, 8); }
            for (LivingEntity e : foes(p, 10)) if (e.isInvertedHealAndHarm()) give(e, MobEffects.WEAKNESS, 600, 1);
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F);
        });
        put("goodberry_juice", "Goodberry Burst", "heals 10 hearts at once", p -> {
            p.heal(20); ring(p, ParticleTypes.HEART, 1, 8); sound(p, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.2F);
        });
        put("goodberry_muffin", "Berry Picnic", "you and every player within 8 blocks: full hunger and Regeneration I for 30 s", p -> {
            for (ServerPlayer o : friends(p, 8)) { o.getFoodData().eat(20, 0.8F); give(o, MobEffects.REGENERATION, 600, 0); at(o, ParticleTypes.HEART, 4); }
            sound(p, SoundEvents.PLAYER_BURP, 1.2F);
        });
        put("hogskin_sausage", "Boar's Charge", "you charge 8 blocks ahead, ramming hostiles in the way for 8 damage", p -> {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            for (LivingEntity e : foes(p, 9)) {
                Vec3 d = e.position().subtract(p.position());
                if (d.normalize().dot(look) > 0.6) { hit(p, e, 8); push(p, e, 1.2, 0.5); }
            }
            p.setDeltaMovement(look.scale(2.2).add(0, 0.25, 0)); p.hurtMarked = true;
            give(p, MobEffects.DAMAGE_RESISTANCE, 60, 1);
            ring(p, ParticleTypes.CLOUD, 1, 10); sound(p, SoundEvents.HOGLIN_ATTACK, 1F);
        });
        put("icebergcream", "Glacier Skin", "Resistance II for a minute; whatever hits you is frozen for 4 s", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 1200, 1); lasting(p, "penguincafe_glacier", 1200); at(p, ParticleTypes.SNOWFLAKE, 16); sound(p, SoundEvents.GLASS_PLACE, 0.6F);
        });
        put("lasagnowledge", "Study Session", "160 experience points and doubled spell power, casting speed and cooldowns for 2 minutes", p -> {
            p.giveExperiencePoints(160); give(p, CafeEffects.ARCHMAGE_FOCUS, 2400, 1); ring(p, ParticleTypes.ENCHANT, 1.4, 24); sound(p, SoundEvents.BOOK_PAGE_TURN, 0.8F);
        });
        put("mozhao", "Thunderclaw", "lightning leaps between the 5 nearest hostiles within 14 blocks, 9 damage each", p -> {
            for (LivingEntity e : nearest(p, 14, 5)) { bolt(p, e); hit(p, e, 9); }
            sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.4F);
        });
        put("oakskin_elixir", "Oakskin", "Resistance II and 4 hearts of Absorption for 3 minutes", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 3600, 1); give(p, MobEffects.ABSORPTION, 3600, 1); at(p, ParticleTypes.COMPOSTER, 12); sound(p, SoundEvents.WOOD_PLACE, 0.7F);
        });
        put("paofu", "Storm Hop", "Jump Boost III and no fall damage for a minute; lightning on the 2 nearest hostiles", p -> {
            give(p, MobEffects.JUMP, 1200, 2); give(p, MobEffects.SLOW_FALLING, 1200, 0);
            for (LivingEntity e : nearest(p, 10, 2)) { bolt(p, e); hit(p, e, 8); }
            ring(p, ParticleTypes.CLOUD, 1, 12);
        });
        put("pumpkin_juice", "Harvest Tonic", "half your mana and Regeneration I for 30 s", p -> {
            mana(p, 0.5); give(p, MobEffects.REGENERATION, 600, 0); ring(p, ParticleTypes.HAPPY_VILLAGER, 1, 10);
        });
        put("snowy_tart", "Snow Angel", "Speed II, Slow Falling and 6 hearts of Absorption for a minute", p -> {
            give(p, MobEffects.MOVEMENT_SPEED, 1200, 1); give(p, MobEffects.SLOW_FALLING, 1200, 0); give(p, MobEffects.ABSORPTION, 1200, 2);
            ring(p, ParticleTypes.SNOWFLAKE, 1.2, 20); sound(p, SoundEvents.POWDER_SNOW_STEP, 1.2F);
        });
        put("thunder_cotton_candy", "Storm Cloud", "lightning strikes up to 8 hostiles within 10 blocks for 10 damage", p -> {
            for (LivingEntity e : nearest(p, 10, 8)) { bolt(p, e); hit(p, e, 10); }
            p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 4, p.getZ(), 60, 3, 0.4, 3, 0.01);
        });
        put("wine_beef_stew", "Catacomb Vigor", "Strength II and Resistance I for 2 minutes", p -> {
            give(p, MobEffects.DAMAGE_BOOST, 2400, 1); give(p, MobEffects.DAMAGE_RESISTANCE, 2400, 0); at(p, ParticleTypes.SOUL, 10); sound(p, SoundEvents.WITHER_SKELETON_AMBIENT, 1.4F);
        });
        put("wine_rice", "Blood Risotto", "drains 4 health from every hostile within 10 blocks into you, and Strength I for a minute", p -> {
            float got = 0;
            for (LivingEntity e : foes(p, 10)) { hit(p, e, 4); got += 4; at(e, BLOOD, 8); }
            p.heal(got); give(p, MobEffects.DAMAGE_BOOST, 1200, 0); sound(p, SoundEvents.WARDEN_HEARTBEAT, 0.8F);
        });
        put("hogskin_slice", "Crackling", "Haste II and Strength I for a minute", p -> {
            give(p, MobEffects.DIG_SPEED, 1200, 1); give(p, MobEffects.DAMAGE_BOOST, 1200, 0); at(p, ParticleTypes.CRIT, 8);
        });
        // --- crafted dishes
        put("amethyst_burger", "Crystal Crunch", "Resistance II and Haste II for 90 s", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 1800, 1); give(p, MobEffects.DIG_SPEED, 1800, 1); ring(p, AMETHYST, 1.2, 16); sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 1F);
        });
        put("salmon_burger", "Boreal Catch", "Water Breathing, Dolphin's Grace and Conduit Power for 5 minutes", p -> {
            give(p, MobEffects.WATER_BREATHING, 6000, 0); give(p, MobEffects.DOLPHINS_GRACE, 6000, 0); give(p, MobEffects.CONDUIT_POWER, 6000, 0);
            ring(p, ParticleTypes.BUBBLE_POP, 1, 16); sound(p, SoundEvents.CONDUIT_ACTIVATE, 1.4F);
        });
        put("frosted_shaved_ice", "Frostbite", "for a minute your blows freeze and slow what they hit", p -> {
            lasting(p, "penguincafe_frostbite", 1200); at(p, ParticleTypes.SNOWFLAKE, 14); sound(p, SoundEvents.GLASS_HIT, 1.4F);
        });
        put("frosted_tamago_sushi", "Cool Head", "Regeneration II for 30 s and Fire Resistance for 3 minutes", p -> {
            give(p, MobEffects.REGENERATION, 600, 1); give(p, MobEffects.FIRE_RESISTANCE, 3600, 0); at(p, ParticleTypes.SNOWFLAKE, 8);
        });
        put("holy_milkshake", "Blessed Shake", "cleanses you, Regeneration II for 30 s; the undead within 8 blocks burn", p -> {
            for (MobEffectInstance i : List.copyOf(p.getActiveEffects())) if (!i.getEffect().value().isBeneficial()) p.removeEffect(i.getEffect());
            give(p, MobEffects.REGENERATION, 600, 1);
            for (LivingEntity e : foes(p, 8)) if (e.isInvertedHealAndHarm()) { e.igniteForSeconds(8); hit(p, e, 6); }
            ring(p, ParticleTypes.GLOW, 1.4, 20); sound(p, SoundEvents.BEACON_POWER_SELECT, 1.8F);
        });
        put("permafrost_popsicle", "Permafrost", "a ring of ice freezes every hostile within 6 blocks for 6 s; you can't be frozen or slowed for 3 minutes", p -> {
            for (LivingEntity e : foes(p, 6)) { e.setTicksFrozen(Math.max(e.getTicksFrozen(), 360)); give(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 4); hit(p, e, 4); }
            lasting(p, "penguincafe_permafrost", 3600); p.setTicksFrozen(0); p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            ring(p, ParticleTypes.SNOWFLAKE, 2.5, 30); sound(p, SoundEvents.GLASS_BREAK, 0.8F);
        });
        put("icebreaker_bread", "Icebreaker", "your next blow in the next minute shatters: 10 damage to every hostile within 3 blocks of what you hit", p -> {
            lasting(p, "penguincafe_icebreaker", 1200); at(p, ParticleTypes.SNOWFLAKE, 12); sound(p, SoundEvents.ANVIL_PLACE, 1.6F);
        });
        put("icebergcream_sandwich", "Iceberg Ahoy", "Resistance II and Dolphin's Grace for 2 minutes", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 2400, 1); give(p, MobEffects.DOLPHINS_GRACE, 2400, 0); at(p, ParticleTypes.SNOWFLAKE, 10);
        });
    }

    // ------------------------------------------------------------------ lasting powers
    private static boolean inPower;

    /** A blow of his own: struck by the player himself, not a spell, a bolt or one of these powers. */
    private static boolean ownBlow(LivingIncomingDamageEvent e, ServerPlayer p) {
        var src = e.getSource();
        return src.getDirectEntity() == p && !src.is(DamageTypes.INDIRECT_MAGIC) && !src.is(DamageTypes.MAGIC)
                && !src.is(DamageTypes.LIGHTNING_BOLT) && !src.is(DamageTypes.FREEZE);
    }

    @SubscribeEvent static void damage(LivingIncomingDamageEvent e) {
        if (inPower) return;
        inPower = true;
        try {
            LivingEntity victim = e.getEntity();
            if (e.getSource().getEntity() instanceof ServerPlayer p && victim != p && ownBlow(e, p)) {
                var d = p.getPersistentData();
                if (on(p, "penguincafe_static")) {   // Static Charge
                    d.remove("penguincafe_static");
                    bolt(p, victim); e.setAmount(e.getAmount() + 10);
                }
                if (on(p, "penguincafe_icebreaker")) {   // Icebreaker
                    d.remove("penguincafe_icebreaker");
                    for (LivingEntity o : victim.level().getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3),
                            o -> o != p && o != victim && o instanceof net.minecraft.world.entity.monster.Enemy && o.isAlive())) hit(p, o, 10);
                    e.setAmount(e.getAmount() + 10);
                    ((ServerLevel) victim.level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                            net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState()), victim.getX(), victim.getY() + 1, victim.getZ(), 60, 1.2, 0.6, 1.2, 0.2);
                    sound(p, SoundEvents.GLASS_BREAK, 0.6F);
                }
                if (on(p, "penguincafe_frostbite")) {   // Frostbite
                    victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 160)); give(victim, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
                    at(victim, ParticleTypes.SNOWFLAKE, 6);
                }
                if (on(p, "penguincafe_lifesteal")) {   // Crimson Feast
                    p.heal(e.getAmount() / 3F); at(p, BLOOD, 4);
                }
            }
            if (victim instanceof ServerPlayer p) {
                var d = p.getPersistentData();
                if (on(p, "penguincafe_dodge") && d.getInt("penguincafe_dodges") > 0
                        && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && e.getSource().getEntity() != null) {   // Mirror Step
                    d.putInt("penguincafe_dodges", d.getInt("penguincafe_dodges") - 1);
                    e.setCanceled(true);
                    p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 16, .3, .5, .3, .05);
                    sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4F);
                    return;
                }
                if (on(p, "penguincafe_permafrost") && e.getSource().is(DamageTypes.FREEZE)) { e.setCanceled(true); return; }   // Permafrost
                if (e.getSource().getEntity() instanceof LivingEntity a && a != p) {
                    if (on(p, "penguincafe_cinder")) { a.igniteForSeconds(5); hit(p, a, 3); at(a, ParticleTypes.FLAME, 6); }   // Inner Furnace
                    if (on(p, "penguincafe_glacier")) {   // Glacier Skin
                        a.setTicksFrozen(Math.max(a.getTicksFrozen(), 240)); give(a, MobEffects.MOVEMENT_SLOWDOWN, 80, 4);
                        if (a instanceof Mob m) m.setTarget(null);
                        at(a, ParticleTypes.SNOWFLAKE, 8);
                    }
                }
            }
        } finally {
            inPower = false;
        }
    }

    /** Permafrost: no freezing and no Slowness while it lasts. */
    @SubscribeEvent static void permafrost(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && (p.tickCount & 7) == 0 && on(p, "penguincafe_permafrost")) {
            if (p.getTicksFrozen() > 0) p.setTicksFrozen(0);
            if (p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
    }
}
