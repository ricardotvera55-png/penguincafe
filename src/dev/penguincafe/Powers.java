package dev.penguincafe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * brew.9 (his "the masterwork is an unique powerful boost"): every café drink has its own Masterwork power, used once
 * when a Masterwork cup is drunk, on top of the shared Masterwork boons (Inspired, cleanse, hearts, mana, two sips).
 * Frost powers are his drinks', cosmic ones his wife's.
 */
@EventBusSubscriber(modid = PenguinCafe.ID)
final class Powers {
    private Powers() { }

    record Power(String name, String text, Consumer<ServerPlayer> use) { }

    static final Map<String, Power> ALL = new HashMap<>();
    static Power of(String id) { return ALL.get(id); }

    private static void put(String id, String name, String text, Consumer<ServerPlayer> use) { ALL.put(id, new Power(name, text, use)); }

    // ------------------------------------------------------------------ helpers
    private static List<LivingEntity> foes(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(p) <= r * r);
    }
    private static List<ServerPlayer> friends(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(r), o -> o.isAlive());
    }
    private static void give(LivingEntity e, Holder<MobEffect> fx, int ticks, int amp) { e.addEffect(new MobEffectInstance(fx, ticks, amp)); }
    private static void ring(ServerPlayer p, ParticleOptions o, double r, int n) {
        ServerLevel w = p.serverLevel();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            w.sendParticles(o, p.getX() + Math.cos(a) * r, p.getY() + 0.4, p.getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0.02);
        }
    }
    private static void at(LivingEntity e, ParticleOptions o, int n) {
        ((ServerLevel) e.level()).sendParticles(o, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), n, 0.3, 0.4, 0.3, 0.05);
    }
    private static void sound(ServerPlayer p, SoundEvent s, float pitch) { p.serverLevel().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 0.9F, pitch); }
    private static void hit(ServerPlayer p, LivingEntity e, float amount) { e.hurt(p.damageSources().indirectMagic(p, p), amount); }
    private static void push(ServerPlayer p, LivingEntity e, double strength, double up) {
        Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : d.normalize();
        e.push(d.x * strength, up, d.z * strength);
        e.hurtMarked = true;
    }
    private static void mana(ServerPlayer p, double part) {
        var max = CafeEffects.attr("irons_spellbooks:max_mana");
        Mana.add(p, (float) ((p.getAttributes().hasAttribute(max) ? p.getAttributeValue(max) : 100) * part));
    }
    private static long now(ServerPlayer p) { return p.level().getGameTime(); }

    // ------------------------------------------------------------------ the powers, one per drink
    static {
        put("moka_espresso", "Second Wind", "fills your hunger and gives Haste III and Speed II for a minute", p -> {
            p.getFoodData().eat(20, 1F);
            give(p, MobEffects.DIG_SPEED, 1200, 2); give(p, MobEffects.MOVEMENT_SPEED, 1200, 1);
            ring(p, ParticleTypes.CLOUD, 1, 12); sound(p, SoundEvents.PLAYER_LEVELUP, 1.6F);
        });
        put("turkish_coffee", "Seen in the Grounds", "every hostile within 48 blocks glows for a minute", p -> {
            for (LivingEntity e : foes(p, 48)) give(e, MobEffects.GLOWING, 1200, 0);
            sound(p, SoundEvents.ENDER_EYE_DEATH, 0.8F);
        });
        put("cascara_tea", "Cherry Harvest", "every crop within 6 blocks grows as if bone-mealed twice", p -> {
            ServerLevel w = p.serverLevel();
            for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-6, -2, -6), p.blockPosition().offset(6, 2, 6)))
                if (w.getBlockState(b).getBlock() instanceof CropBlock)
                    for (int i = 0; i < 2; i++) if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), w, b.immutable()))
                        w.sendParticles(ParticleTypes.HAPPY_VILLAGER, b.getX() + .5, b.getY() + .6, b.getZ() + .5, 3, .3, .2, .3, 0);
            sound(p, SoundEvents.BONE_MEAL_USE, 1F);
        });
        put("cafe_de_olla", "Hearth Warmth", "heals every player within 8 blocks by 6 hearts and warms them", p -> {
            for (ServerPlayer o : friends(p, 8)) { o.heal(12); o.setTicksFrozen(0); at(o, ParticleTypes.FLAME, 8); }
            sound(p, SoundEvents.CAMPFIRE_CRACKLE, 1F);
        });
        put("egg_coffee", "Golden Yolk", "8 golden hearts of Absorption for two minutes", p -> {
            give(p, MobEffects.ABSORPTION, 2400, 3); at(p, ParticleTypes.WAX_ON, 12); sound(p, SoundEvents.ARMOR_EQUIP_GOLD.value(), 1.2F);
        });
        put("cafe_bombon", "Sweet Rush", "Speed III and Jump Boost II for 40 seconds", p -> {
            give(p, MobEffects.MOVEMENT_SPEED, 800, 2); give(p, MobEffects.JUMP, 800, 1); ring(p, ParticleTypes.HEART, 1, 6);
        });
        put("dalgona_coffee", "Whipped Up", "launches you high into the air and lets you float down", p -> {
            p.setDeltaMovement(p.getDeltaMovement().x, 1.6, p.getDeltaMovement().z); p.hurtMarked = true;
            give(p, MobEffects.SLOW_FALLING, 400, 0); ring(p, ParticleTypes.CLOUD, 1.2, 16); sound(p, SoundEvents.BREEZE_JUMP, 1F);
        });
        put("mocha", "Chocolate Armour", "Resistance II for 90 seconds", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 1800, 1); at(p, ParticleTypes.SQUID_INK, 10); sound(p, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1F);
        });
        put("pumpkin_spice_latte", "Harvest Moon", "hostiles within 10 blocks are Weakened and Slowed for 20 seconds", p -> {
            for (LivingEntity e : foes(p, 10)) { give(e, MobEffects.WEAKNESS, 400, 1); give(e, MobEffects.MOVEMENT_SLOWDOWN, 400, 1); at(e, ParticleTypes.SMOKE, 8); }
            sound(p, SoundEvents.WITCH_CELEBRATE, 1F);
        });
        put("greek_frappe", "Sea Breeze", "a gust throws every hostile within 7 blocks far away", p -> {
            for (LivingEntity e : foes(p, 7)) push(p, e, 2.2, 0.6);
            ring(p, ParticleTypes.GUST, 2, 10); sound(p, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1F);
        });
        put("cafe_cubano", "Havana Heat", "Strength II for a minute", p -> {
            give(p, MobEffects.DAMAGE_BOOST, 1200, 1); at(p, ParticleTypes.LAVA, 6); sound(p, SoundEvents.BLAZE_SHOOT, 1.2F);
        });
        put("yuanyang", "Two Rivers", "restores your health and hunger completely", p -> {
            p.setHealth(p.getMaxHealth()); p.getFoodData().eat(20, 1F); ring(p, ParticleTypes.HAPPY_VILLAGER, 1, 12); sound(p, SoundEvents.PLAYER_LEVELUP, 1.2F);
        });
        put("espresso_romano", "She-Wolf of Rome", "a tamed wolf comes to fight beside you", p -> {
            Wolf wolf = EntityType.WOLF.create(p.serverLevel());
            if (wolf == null) return;
            wolf.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            wolf.tame(p); wolf.setHealth(wolf.getMaxHealth());
            p.serverLevel().addFreshEntity(wolf);
            at(wolf, ParticleTypes.HEART, 6); sound(p, SoundEvents.WOLF_AMBIENT, 1F);
        });
        put("arcane_espresso", "Arcane Surge", "fills your mana to the top", p -> {
            mana(p, 1); ring(p, ParticleTypes.ENCHANT, 1.2, 20); sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F);
        });
        put("mana_mocha", "Mana Spring", "your mana flows back three times as fast for two minutes", p -> {
            give(p, CafeEffects.MOONLIT_FOCUS, 2400, 2); ring(p, ParticleTypes.ENCHANT, 1, 14);
        });
        put("ristretto_elixir", "Last Drop", "Strength III for 20 seconds", p -> {
            give(p, MobEffects.DAMAGE_BOOST, 400, 2); at(p, ParticleTypes.CRIT, 14); sound(p, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F);
        });
        put("cold_brew_of_focus", "Perfect Focus", "spell power, faster casting and shorter cooldowns, doubled for two minutes", p -> {
            give(p, CafeEffects.ARCHMAGE_FOCUS, 2400, 1); ring(p, ParticleTypes.END_ROD, 1, 10);
        });
        put("cosmic_latte", "Starfall", "stars rain on every hostile within 10 blocks for heavy damage", p -> {
            for (LivingEntity e : foes(p, 10)) { hit(p, e, 10); ((ServerLevel) e.level()).sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 3, e.getZ(), 20, .2, 1.5, .2, .05); }
            sound(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7F);
        });
        put("caramel_magic_latte", "Sweet Tooth", "full hunger and saturation and 4 hearts of Absorption", p -> {
            p.getFoodData().eat(20, 1F); give(p, MobEffects.ABSORPTION, 2400, 1); at(p, ParticleTypes.WAX_ON, 10);
        });
        put("cinder_roast", "Firestorm", "every hostile within 8 blocks bursts into flame", p -> {
            for (LivingEntity e : foes(p, 8)) { e.igniteForSeconds(8); hit(p, e, 6); at(e, ParticleTypes.FLAME, 12); }
            sound(p, SoundEvents.FIRECHARGE_USE, 1F);
        });
        put("thunderhead_shot", "Thunderclap", "lightning strikes the three nearest hostiles within 16 blocks", p -> {
            List<LivingEntity> l = new java.util.ArrayList<>(foes(p, 16));
            l.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
            for (int i = 0; i < Math.min(3, l.size()); i++) {
                LivingEntity e = l.get(i);
                var bolt = EntityType.LIGHTNING_BOLT.create(p.serverLevel());
                if (bolt != null) { bolt.moveTo(e.position()); bolt.setVisualOnly(true); p.serverLevel().addFreshEntity(bolt); }
                hit(p, e, 12);
            }
        });
        put("sanctified_macchiato", "Sanctuary", "heals every player within 8 blocks fully and smites the undead", p -> {
            for (ServerPlayer o : friends(p, 8)) { o.setHealth(o.getMaxHealth()); at(o, ParticleTypes.GLOW, 8); }
            for (LivingEntity e : foes(p, 8)) if (e.isInvertedHealAndHarm()) { hit(p, e, 14); at(e, ParticleTypes.END_ROD, 10); }
            sound(p, SoundEvents.BEACON_ACTIVATE, 1.4F);
        });
        put("bloodmoon_ristretto", "Blood Pact", "drains 4 health from every hostile within 8 blocks and heals you by it", p -> {
            float got = 0;
            for (LivingEntity e : foes(p, 8)) { hit(p, e, 4); got += 4; at(e, net.minecraft.core.particles.DustParticleOptions.REDSTONE, 10); }
            p.heal(got); sound(p, SoundEvents.WARDEN_HEARTBEAT, 1F);
        });
        put("evokers_cortado", "Fang Circle", "two rings of evoker fangs bite all around you", p -> {
            ServerLevel w = p.serverLevel();
            for (int ringNo = 1; ringNo <= 2; ringNo++)
                for (int i = 0; i < 6 + ringNo * 4; i++) {
                    double a = i * Math.PI * 2 / (6 + ringNo * 4), r = 1.5 + ringNo * 1.5;
                    w.addFreshEntity(new EvokerFangs(w, p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r, (float) a, ringNo * 4, p));
                }
            sound(p, SoundEvents.EVOKER_CAST_SPELL, 1F);
        });
        put("wildwood_mocha", "Thornburst", "thorns poison every hostile within 8 blocks", p -> {
            for (LivingEntity e : foes(p, 8)) { give(e, MobEffects.POISON, 200, 1); hit(p, e, 3); at(e, ParticleTypes.COMPOSTER, 10); }
            sound(p, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8F);
        });
        put("abyssal_black_brew", "Void Gaze", "every hostile within 10 blocks withers", p -> {
            for (LivingEntity e : foes(p, 10)) { give(e, MobEffects.WITHER, 200, 1); at(e, ParticleTypes.SCULK_SOUL, 8); }
            sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 1.2F);
        });
        put("frostpeak_frappe", "Frost Nova", "a burst of ice freezes every hostile within 8 blocks solid", p -> {
            for (LivingEntity e : foes(p, 8)) {
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 400)); give(e, MobEffects.MOVEMENT_SLOWDOWN, 200, 4);
                e.hurt(p.damageSources().freeze(), 8); at(e, ParticleTypes.SNOWFLAKE, 14);
            }
            ring(p, ParticleTypes.SNOWFLAKE, 3, 30); sound(p, SoundEvents.GLASS_BREAK, 0.6F);
        });
        put("moonlit_mana_latte", "Lunar Leap", "Jump Boost IV and Slow Falling for a minute", p -> {
            give(p, MobEffects.JUMP, 1200, 3); give(p, MobEffects.SLOW_FALLING, 1200, 0); ring(p, ParticleTypes.END_ROD, 1, 8);
        });
        put("archmages_latte", "Archmage's Command", "every spell cooldown is reset at once", p -> {
            try {
                var md = io.redspace.ironsspellbooks.api.magic.MagicData.getPlayerMagicData(p);
                md.getPlayerCooldowns().clearCooldowns();
                md.getPlayerCooldowns().syncToPlayer(p);
            } catch (Throwable t) { PenguinCafe.LOG.warn("Penguin Café: could not reset cooldowns", t); }
            ring(p, ParticleTypes.ENCHANT, 1.5, 24); sound(p, SoundEvents.ILLUSIONER_CAST_SPELL, 1.2F);
        });
        put("phoenix_flat_white", "Rebirth", "the next killing blow in the next 10 minutes is cancelled: you rise in flames", p -> {
            p.getPersistentData().putLong("penguincafe_phoenix", now(p) + 12000);
            at(p, ParticleTypes.FLAME, 16); sound(p, SoundEvents.BLAZE_AMBIENT, 1.4F);
        });
        put("starfall_cappuccino", "Blink", "teleports you up to 16 blocks where you look", p -> {
            Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(16));
            var hit = p.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 dest = hit.getLocation().subtract(p.getLookAngle().scale(0.8));
            p.serverLevel().sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, .3, .6, .3, .3);
            p.teleportTo(dest.x, dest.y - 1.2, dest.z); p.fallDistance = 0;
            sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.2F);
        });
        put("spellweavers_mocha", "Spellweave", "much faster casting and mana back for two minutes", p -> {
            give(p, CafeEffects.SPELLWEAVER_FOCUS, 2400, 2); ring(p, ParticleTypes.ENCHANT, 1, 16);
        });
        put("runic_cold_foam", "Runic Ward", "Resistance III for 20 seconds", p -> {
            give(p, MobEffects.DAMAGE_RESISTANCE, 400, 2); ring(p, ParticleTypes.ENCHANTED_HIT, 1.2, 16); sound(p, SoundEvents.SHIELD_BLOCK, 0.8F);
        });
        put("shadowstep_brew", "Backstab", "your next melee hit in the next minute does triple damage", p -> {
            p.getPersistentData().putLong("penguincafe_backstab", now(p) + 1200);
            at(p, ParticleTypes.SMOKE, 16); sound(p, SoundEvents.PHANTOM_FLAP, 1.4F);
        });
        put("wyrmfire_espresso", "Dragon's Breath", "breathes fire on every hostile in front of you, 10 blocks long", p -> {
            Vec3 look = p.getLookAngle();
            for (LivingEntity e : foes(p, 10)) {
                Vec3 d = e.position().subtract(p.position()).normalize();
                if (d.dot(look) > 0.5) { hit(p, e, 12); e.igniteForSeconds(6); }
            }
            for (int i = 1; i < 10; i++) p.serverLevel().sendParticles(ParticleTypes.DRAGON_BREATH, p.getX() + look.x * i, p.getEyeY() + look.y * i, p.getZ() + look.z * i, 6, .3 * i / 4, .3 * i / 4, .3 * i / 4, .01);
            sound(p, SoundEvents.ENDER_DRAGON_SHOOT, 1F);
        });
        put("fairy_ring_frappe", "Fairy Fortune", "Luck III and Hero of the Village for 10 minutes (better trades)", p -> {
            give(p, MobEffects.LUCK, 12000, 2); give(p, MobEffects.HERO_OF_THE_VILLAGE, 12000, 0); ring(p, ParticleTypes.HAPPY_VILLAGER, 1.2, 16);
        });
        put("golems_grind", "Groundslam", "slams the ground: hostiles within 6 blocks are thrown up and hurt", p -> {
            for (LivingEntity e : foes(p, 6)) { hit(p, e, 8); push(p, e, 0.6, 0.9); }
            p.serverLevel().sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, p.getBlockStateOn()), p.getX(), p.getY() + .1, p.getZ(), 60, 2.5, .1, 2.5, .2);
            sound(p, SoundEvents.IRON_GOLEM_ATTACK, 0.8F);
        });
        put("sirens_sea_salt_latte", "Tidecall", "Conduit Power and Dolphin's Grace for 5 minutes; water foes within 16 blocks are hurt", p -> {
            give(p, MobEffects.CONDUIT_POWER, 6000, 0); give(p, MobEffects.DOLPHINS_GRACE, 6000, 0);
            for (LivingEntity e : foes(p, 16)) if (e.isInWaterOrBubble()) { hit(p, e, 10); at(e, ParticleTypes.BUBBLE_POP, 10); }
            sound(p, SoundEvents.CONDUIT_ACTIVATE, 1F);
        });
        put("chronomancers_cold_brew", "Time Stop", "every hostile within 10 blocks is frozen in time for 6 seconds", p -> {
            for (LivingEntity e : foes(p, 10)) {
                give(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 127); give(e, MobEffects.WEAKNESS, 120, 127); give(e, MobEffects.DIG_SLOWDOWN, 120, 127);
                if (e instanceof Mob m) m.setTarget(null);
                at(e, ParticleTypes.REVERSE_PORTAL, 12);
            }
            sound(p, SoundEvents.BELL_RESONATE, 1.6F);
        });
        put("cosmic_london_fog", "Nebula Shroud", "you vanish: invisible for 40 seconds and every hostile within 16 blocks loses you", p -> {
            give(p, MobEffects.INVISIBILITY, 800, 0);
            for (LivingEntity e : foes(p, 16)) if (e instanceof Mob m && m.getTarget() == p) m.setTarget(null);
            p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, .6, .8, .6, .05);
        });
        put("starlit_chai", "Constellation", "every player within 8 blocks gets Regeneration II for 30 seconds", p -> {
            for (ServerPlayer o : friends(p, 8)) { give(o, MobEffects.REGENERATION, 600, 1); at(o, ParticleTypes.END_ROD, 8); }
        });
        put("aurora_matcha_latte", "Aurora Curtain", "every player within 8 blocks gets 6 hearts of Absorption for a minute", p -> {
            for (ServerPlayer o : friends(p, 8)) { give(o, MobEffects.ABSORPTION, 1200, 2); at(o, ParticleTypes.GLOW, 8); }
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
        });
        put("nebula_rose_tea", "Gravity Well", "pulls every hostile within 10 blocks into a crushing knot in front of you", p -> {
            Vec3 c = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
            for (LivingEntity e : foes(p, 10)) {
                Vec3 d = c.subtract(e.position());
                e.setDeltaMovement(d.scale(0.35).add(0, 0.2, 0)); e.hurtMarked = true;
                hit(p, e, 6);
            }
            p.serverLevel().sendParticles(ParticleTypes.PORTAL, c.x, c.y + 1, c.z, 60, 1, 1, 1, .8);
            sound(p, SoundEvents.ENDERMAN_STARE, 1.4F);
        });
        put("penguin_affogato", "Penguin Slide", "you belly-slide: Speed IV and Dolphin's Grace for 30 seconds, and no fall damage", p -> {
            give(p, MobEffects.MOVEMENT_SPEED, 600, 3); give(p, MobEffects.DOLPHINS_GRACE, 600, 0); give(p, MobEffects.SLOW_FALLING, 600, 0);
            ring(p, ParticleTypes.SNOWFLAKE, 1, 14); sound(p, SoundEvents.PLAYER_SPLASH, 1.4F);
        });
        put("twilight_butterfly_pea_tea", "Butterfly Drift", "Speed II, Jump Boost II and Slow Falling for 90 seconds", p -> {
            give(p, MobEffects.MOVEMENT_SPEED, 1800, 1); give(p, MobEffects.JUMP, 1800, 1); give(p, MobEffects.SLOW_FALLING, 1800, 0);
            ring(p, ParticleTypes.CHERRY_LEAVES, 1, 16);
        });
    }

    // ------------------------------------------------------------------ lasting powers
    @SubscribeEvent static void damage(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p) {   // Backstab
            var d = p.getPersistentData();
            if (d.getLong("penguincafe_backstab") > now(p)) {
                d.remove("penguincafe_backstab");
                e.setAmount(e.getAmount() * 3);
                at(e.getEntity(), ParticleTypes.CRIT, 20);
                sound(p, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F);
            }
        }
        if (e.getEntity() instanceof ServerPlayer p && e.getAmount() >= p.getHealth() + p.getAbsorptionAmount()) {   // Rebirth
            var d = p.getPersistentData();
            if (d.getLong("penguincafe_phoenix") > now(p) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                d.remove("penguincafe_phoenix");
                e.setCanceled(true);
                p.setHealth(p.getMaxHealth() / 2);
                give(p, MobEffects.FIRE_RESISTANCE, 600, 0); give(p, MobEffects.REGENERATION, 200, 1);
                for (LivingEntity f : foes(p, 6)) { f.igniteForSeconds(6); push(p, f, 1.2, 0.4); }
                p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, .8, 1, .8, .1);
                sound(p, SoundEvents.TOTEM_USE, 1.3F);
                p.displayClientMessage(Component.literal("Rebirth: you rise from the flames!").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }
}
