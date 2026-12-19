package dev.penguincafe;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Vector3f;

/**
 * brew.6 (Ricardo: "make the barista penguin better, more animations, make it actually interact with coffee"). The
 * penguins themselves, their bodies and their own animations live in Penguin Pals; this is what the café adds around
 * them, found at run time (any mob whose entity id has "penguin" in it, so there is no build dependency on Penguin Pals):
 * <ul>
 * <li>At a Moka Pot or Cezve that is brewing (or on heat, for a Barista) a penguin looks into it and stirs: its flipper
 *     swings, a spoon clinks, coffee-brown flecks swirl up. When the pot finishes, the penguins at it hop for joy.</li>
 * <li>A ready pot calls the nearest Barista within eight blocks (a penguin whose saved data says "barista", or one
 *     name-tagged with "Barista"). It takes a cup from the pot, carries it in its flipper with steam rising off it,
 *     walks it to the nearest café table with room (within ten blocks), sets it down and goes back for the next. If it cannot get there in 20 seconds the cup goes back into
 *     the pot.</li>
 * <li>At the café table a penguin that takes a cup on its break drinks it (a sip, coffee drops, a happy puff), and a
 *     penguin that sets a cup down gives the table a little flourish and a puff of steam.</li>
 * <li>brew.6 round 45: a barista with cups on its table wipes it down now and then; a penguin at the table turns,
 *     waves and hops when a player walks up (once a minute and a half per player); and a penguin near a player who
 *     drinks a coffee hops along, while one of her teas brings petals and a little heart over it.</li>
 * <li>round 47: in the rain a penguin at the table shakes the water off now and then, and a penguin beside a pot
 *     watches you pour a cup and cheers.</li>
 * </ul>
 */
@EventBusSubscriber(modid = PenguinCafe.ID)
public final class PenguinBarista {
    private PenguinBarista() { }

    // ------------------------------------------------------------------ who is a penguin, who is the barista
    private static final Map<EntityType<?>, Boolean> PENGUIN = new IdentityHashMap<>();
    static boolean penguin(Mob m) {
        return PENGUIN.computeIfAbsent(m.getType(), t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().contains("penguin"));
    }

    /** Looked up at most once a minute per penguin (its saved data is read as text, so a job of any shape matches). */
    private static final Map<Mob, long[]> SEEN = new WeakHashMap<>();
    static boolean barista(Mob m, long now) {
        if (!penguin(m)) return false;
        long[] c = SEEN.get(m);
        if (c != null && now - c[0] < 1200) return c[1] == 1;
        boolean b = m.hasCustomName() && m.getCustomName().getString().toLowerCase(Locale.ROOT).contains("barista");
        if (!b) b = jobIsBarista(m);   // brew.7: Penguin Pals saves its job as a number, so ask the penguin itself
        if (!b) {
            try { b = m.saveWithoutId(new CompoundTag()).toString().toLowerCase(Locale.ROOT).contains("barista"); }
            catch (RuntimeException e) { b = false; }
        }
        SEEN.put(m, new long[]{now, b ? 1 : 0});
        return b;
    }

    /** brew.7: a penguin with a public job() (Penguin Pals' Penguin) whose job is named BARISTA; found by reflection
     *  so the café still needs no Penguin Pals at build time. One lookup per entity class. */
    private static final Map<Class<?>, java.lang.reflect.Method> JOB = new IdentityHashMap<>();
    static boolean jobIsBarista(Mob m) {
        java.lang.reflect.Method f = JOB.computeIfAbsent(m.getClass(), k -> {
            try {
                java.lang.reflect.Method x = k.getMethod("job");
                return x.getParameterCount() == 0 && x.getReturnType().isEnum() ? x : null;
            } catch (ReflectiveOperationException | RuntimeException e) { return null; }
        });
        if (f == null) return false;
        try {
            Object j = f.invoke(m);
            return j instanceof Enum<?> en && en.name().equalsIgnoreCase("barista");
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }

    static List<Mob> near(ServerLevel w, BlockPos pos, double r) {
        return w.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(r, 1.5, r), m -> m.isAlive() && penguin(m));
    }

    static void look(Mob m, double x, double y, double z) { m.getLookControl().setLookAt(x, y, z); }
    /** round 55: the first time each morning a barista stands at a pot, it stretches: both flippers up, a hop, a
     *  little whistle and a puff of breath in the cool air. Once a day for each barista. */
    static final Map<Mob, Long> MORNING = new WeakHashMap<>();
    static void morning(ServerLevel w, List<Mob> ps, long now) {
        long tod = w.getDayTime() % 24000L;
        if (tod >= 1500 || !w.dimensionType().hasSkyLight()) return;
        long day = w.getDayTime() / 24000L;
        for (Mob m : ps) {
            if (RUNS.containsKey(m) || !barista(m, now)) continue;
            Long last = MORNING.get(m);
            if (last != null && last == day) continue;
            MORNING.put(m, day);
            m.swing(InteractionHand.MAIN_HAND, true);
            m.swing(InteractionHand.OFF_HAND, true);
            hop(m);
            w.playSound(null, m.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, 0.35F, 1.6F);
            double hy = m.getY() + m.getBbHeight() * 0.85;
            Vec3 f = m.getLookAngle();
            w.sendParticles(ParticleTypes.WHITE_SMOKE, m.getX() + f.x * 0.3, hy, m.getZ() + f.z * 0.3, 2, 0.04, 0.02, 0.04, 0.005);
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.25, m.getZ(), 2, 0.2, 0.1, 0.2, 0);
        }
    }

    static void flipper(Mob m) { m.swing(InteractionHand.MAIN_HAND, true); }
    static void hop(Mob m) {
        if (!m.onGround()) return;
        m.setDeltaMovement(m.getDeltaMovement().add(0, 0.32, 0));
        m.hasImpulse = true;
    }

    static final DustParticleOptions COFFEE = new DustParticleOptions(new Vector3f(0.45F, 0.27F, 0.12F), 0.7F);
    static final DustParticleOptions CREMA = new DustParticleOptions(new Vector3f(0.86F, 0.64F, 0.38F), 0.6F);

    // ------------------------------------------------------------------ at the pot
    /** From the pot's own tick, every half second. */
    static void atPot(ServerLevel w, BlockPos pos, Brewer.Tile t) {
        long now = w.getGameTime();
        if (t.cups > 0) call(w, pos, now);
        List<Mob> ps = near(w, pos, 2.5);
        if (ps.isEmpty()) return;
        morning(w, ps, now);
        boolean hot = Brewer.heated(w, pos);
        boolean brewing = t.cups == 0 && t.water && t.loaded && hot;
        double cx = pos.getX() + 0.5, cz = pos.getZ() + 0.5, top = pos.getY() + (t.block().kind == Brewer.Kind.MOKA ? 0.65 : 0.4);
        for (Mob m : ps) {
            if (RUNS.containsKey(m)) continue;
            look(m, cx, top, cz);
            if ((brewing || (hot && barista(m, now))) && ((now / 10) + m.getId()) % 4 == 0) {   // stir, every two seconds
                flipper(m);
                w.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.NEUTRAL, 0.25F, 1.8F + w.random.nextFloat() * 0.2F);
                for (int i = 0; i < 4; i++) {
                    double a = (now % 40) / 40.0 * Math.PI * 2 + i * Math.PI / 2;
                    w.sendParticles(i % 2 == 0 ? COFFEE : CREMA, cx + Math.cos(a) * 0.16, top + 0.05, cz + Math.sin(a) * 0.16, 1, 0, 0.03, 0, 0);
                }
            }
        }
        if (t.cups == 0) return;
        for (Mob m : ps) {   // a ready pot: the barista takes one cup to the café table (one penguin at a time)
            if (RUNS.containsKey(m) || !(m instanceof PathfinderMob) || !barista(m, now)) continue;
            BlockPos table = table(w, pos);
            if (table == null) return;
            ItemStack cup = new ItemStack(t.block().drink().get());
            t.cups--;
            if (t.cups == 0) Block.popResource(w, pos.above(), new ItemStack(PenguinCafe.SPENT_GROUNDS.get()));
            t.changed();
            flipper(m);
            w.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.7F, 1.2F);
            w.sendParticles(COFFEE, cx, top, cz, 6, 0.08, 0.05, 0.08, 0);
            RUNS.put(m, new Run(w, table, pos, cup, now));
            carry(m, cup);
            walk(m, table);
            return;
        }
    }

    /** A ready pot calls the nearest free barista within eight blocks over (if a café table nearby has room). */
    static void call(ServerLevel w, BlockPos pos, long now) {
        Mob best = null;
        double bd = Double.MAX_VALUE;
        Vec3 c = Vec3.atCenterOf(pos);
        for (Mob m : w.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(8, 3, 8), m -> m.isAlive() && penguin(m))) {
            double d = m.distanceToSqr(c);
            if (RUNS.containsKey(m) || d < 2.5 * 2.5 || !(m instanceof PathfinderMob) || !barista(m, now)) continue;
            if (d < bd) { bd = d; best = m; }
        }
        if (best == null || table(w, pos) == null) return;
        ((PathfinderMob) best).getNavigation().moveTo(c.x, pos.getY(), c.z, 1.0);
    }

    /** From the pot, when a brew finishes: the penguins at it hop. */
    static void brewed(ServerLevel w, BlockPos pos) {
        for (Mob m : near(w, pos, 3)) {
            hop(m);
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 4, 0.25, 0.15, 0.25, 0);
        }
    }

    /** The nearest café table with room, within ten blocks (three up or down). */
    static BlockPos table(ServerLevel w, BlockPos from) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-10, -3, -10), from.offset(10, 3, 10)))
            if (w.getBlockEntity(p) instanceof CafeTable.Tile t && t.count() < CafeTable.CUPS) {
                double d = p.distSqr(from);
                if (d < bd) { bd = d; best = p.immutable(); }
            }
        return best;
    }

    static void walk(Mob m, BlockPos table) {
        if (m instanceof PathfinderMob pm) pm.getNavigation().moveTo(table.getX() + 0.5, table.getY(), table.getZ() + 0.5, 1.0);
    }

    // ------------------------------------------------------------------ the walk to the table
    record Run(ServerLevel level, BlockPos table, BlockPos pot, ItemStack cup, long start) { }
    private static final Map<Mob, Run> RUNS = new WeakHashMap<>();

    @SubscribeEvent static void tick(LevelTickEvent.Post e) {
        if (RUNS.isEmpty() || !(e.getLevel() instanceof ServerLevel w)) return;
        long now = w.getGameTime();
        List<Map.Entry<Mob, Run>> done = new ArrayList<>();
        for (Iterator<Map.Entry<Mob, Run>> it = RUNS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Mob m = en.getKey();
            Run r = en.getValue();
            if (r.level() != w) continue;
            if (m == null || !m.isAlive() || m.level() != w) { it.remove(); if (m != null) Block.popResource(w, m.blockPosition(), r.cup()); continue; }
            Vec3 at = Vec3.atBottomCenterOf(r.table());
            double d = m.position().distanceToSqr(at.x, Math.min(m.getY(), at.y), at.z);
            if (d < 2.4 * 2.4) { done.add(en); continue; }
            if (now - r.start() > 400) { it.remove(); giveBack(w, m, r); continue; }
            if ((now - r.start()) % 20 == 0) { walk(m, r.table()); look(m, at.x, at.y + 1, at.z); }
            if ((now - r.start()) % 8 == 0) {   // a careful waddle: a drop of steam off the cup now and then
                Vec3 f = Vec3.directionFromRotation(0, m.yBodyRot).scale(m.getBbWidth() * 0.5 + 0.1);
                w.sendParticles(ParticleTypes.WHITE_SMOKE, m.getX() + f.x, m.getY() + m.getBbHeight() * 0.62, m.getZ() + f.z, 1, 0.02, 0.02, 0.02, 0.005);
            }
        }
        for (var en : done) {
            RUNS.remove(en.getKey());
            serve(w, en.getKey(), en.getValue());
        }
    }

    /** The cup goes onto the table (a flourish, a puff of steam), or back into the pot if the table filled meanwhile. */
    static void serve(ServerLevel w, Mob m, Run r) {
        carry(m, ItemStack.EMPTY);
        if (!(w.getBlockEntity(r.table()) instanceof CafeTable.Tile t)) { giveBack(w, m, r); return; }
        ItemStack rest = t.cups.insertItem(0, r.cup().copy(), false);
        if (!rest.isEmpty()) { giveBack(w, m, r); return; }
        t.touched = w.getGameTime();
        t.seen = t.count();
        Vec3 at = Vec3.atBottomCenterOf(r.table());
        look(m, at.x, at.y + 1, at.z);
        flipper(m);
        hop(m);
        w.playSound(null, r.table(), SoundEvents.DECORATED_POT_INSERT, SoundSource.NEUTRAL, 0.6F, 1.5F);
        w.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y + 1.2, at.z, 4, 0.2, 0.05, 0.2, 0.01);
        w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 3, 0.2, 0.1, 0.2, 0);
        // more in the pot: back for the next cup
        if (w.getBlockEntity(r.pot()) instanceof Brewer.Tile p && p.cups > 0 && m instanceof PathfinderMob pm)
            pm.getNavigation().moveTo(r.pot().getX() + 0.5, r.pot().getY(), r.pot().getZ() + 0.5, 1.0);
    }

    static void giveBack(ServerLevel w, Mob m, Run r) {
        carry(m, ItemStack.EMPTY);
        if (w.getBlockEntity(r.pot()) instanceof Brewer.Tile p && p.block().drink().get() == r.cup().getItem() && p.cups < 3
                && !(p.water && p.loaded)) {
            p.cups++;
            p.changed();
        } else Block.popResource(w, m.blockPosition(), r.cup());
    }

    // ------------------------------------------------------------------ at the café table
    /** From the table's own tick, every half second: who set a cup down, who took one for their break. */
    static void atTable(ServerLevel w, BlockPos pos, CafeTable.Tile t) {
        int n = t.count();
        if (t.seen < 0) { t.seen = n; t.snap(); return; }
        if (n == t.seen) {
            long k = w.getGameTime() / 10;
            if (k % 2 == 0 && greet(w, pos)) return;
            if (k % 6 == 0) for (Mob m : near(w, pos, 2.5)) if (!RUNS.containsKey(m)) look(m, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5);
            if (n > 0 && (k + pos.asLong()) % 30 == 0) tidy(w, pos);
            if ((k + pos.asLong()) % 16 == 0) shake(w, pos);
            if (n > 0 && k % 3 == 0) night(w, pos, k);
            return;
        }
        boolean byHand = w.getGameTime() - t.touched < 12;   // a player or a villager did it: they have their own sounds
        ItemStack taken = ItemStack.EMPTY;
        if (n < t.seen) for (int i = 0; i < CafeTable.CUPS; i++) if (t.stacks.get(i).isEmpty() && !t.last[i].isEmpty()) { taken = t.last[i]; break; }
        int was = t.seen;
        ItemStack added = ItemStack.EMPTY;
        if (n > was) for (int i = 0; i < CafeTable.CUPS; i++) if (t.last[i].isEmpty() && !t.stacks.get(i).isEmpty()) { added = t.stacks.get(i); break; }
        t.seen = n;
        t.snap();
        // round 56 (fixes round 53): a Masterwork cup set on the table, by anyone, gets a proud little fanfare. The
        // pot's own cups are always plain; Masterwork cups come from Penguin Pals' barista or a player's hands.
        if (Treat.quality(added) >= 3) fanfare(w, pos);
        if (byHand) return;
        List<Mob> ps = near(w, pos, 3);
        if (ps.isEmpty()) return;
        Mob m = ps.get(0);
        for (Mob o : ps) if (o.distanceToSqr(Vec3.atCenterOf(pos)) < m.distanceToSqr(Vec3.atCenterOf(pos))) m = o;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        if (n > was) {   // the barista stocked it
            look(m, x, y, z);
            flipper(m);
            w.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.NEUTRAL, 0.5F, 1.6F);
            w.sendParticles(ParticleTypes.WHITE_SMOKE, x, y + 0.2, z, 3, 0.2, 0.05, 0.2, 0.01);
        } else {         // a penguin's coffee break
            double hy = m.getY() + m.getBbHeight() * 0.8;
            flipper(m);
            w.playSound(null, m.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.6F, 1.3F);
            if (!taken.isEmpty()) w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, taken), m.getX(), hy, m.getZ(), 6, 0.12, 0.05, 0.12, 0.05);
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.25, m.getZ(), 3, 0.2, 0.1, 0.2, 0);
        }
    }

    static int fanfares;   // how many have played (the scratch tests read it)
    static void fanfare(ServerLevel w, BlockPos pos) {
        fanfares++;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.25, z = pos.getZ() + 0.5;
        w.sendParticles(ParticleTypes.END_ROD, x, y, z, 6, 0.18, 0.12, 0.18, 0.02);
        w.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.4F, 1.5F);
        for (Mob m : near(w, pos, 3)) if (!RUNS.containsKey(m)) { look(m, x, y, z); hop(m); }
    }

    /** "" for a coffee, "tea" for a tea, "hers" for one of her teas. */
    static final Set<String> HERS = Set.of("starlit_chai", "aurora_matcha_latte", "nebula_rose_tea", "twilight_butterfly_pea_tea",
            "cosmic_london_fog", "cosmic_london_fog_arcane", "cosmic_latte");   // round 61: her Cosmic Latte too
    static String kind(ItemStack s) {
        if (s.isEmpty()) return "";
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (!id.getNamespace().equals(PenguinCafe.ID)) return "";
        if (HERS.contains(id.getPath())) return "hers";
        if (id.getPath().equals("cascara_tea")) return "tea";
        if (id.getPath().equals("frostpeak_frappe")) return "frost";   // round 61: his own magic cup
        return MAGIC.contains(id.getPath()) ? "magic" : "";
    }

    /** Round 63: you finish a Masterwork cup or dish near penguins: every penguin close by turns to you, flaps both
     *  flippers and hops, gold sparks over their heads, with one bright chime for the lot. */
    static final DustParticleOptions GOLD_MOTE = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.32F), 0.8F);
    static void cheer(ServerLevel w, Player p) {
        List<Mob> ps = near(w, p.blockPosition(), 6);
        if (ps.isEmpty()) return;
        for (Mob m : ps) {
            if (RUNS.containsKey(m)) continue;
            look(m, p.getX(), p.getEyeY(), p.getZ());
            m.swing(InteractionHand.MAIN_HAND, true);
            m.swing(InteractionHand.OFF_HAND, true);
            hop(m);
            // round 68: seen in a cloud game, the wax sparks read as big orange stars; small gold motes read as gold
            w.sendParticles(GOLD_MOTE, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 6, 0.22, 0.12, 0.22, 0.02);
            w.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() + 0.4, m.getZ(), 1, 0.1, 0.05, 0.1, 0.01);
        }
        w.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.4F, 1.8F);
    }

    /** Round 64: what the carried cup is, for the client: a magic coffee (runes) or Masterwork (gold glints). */
    public static boolean isMagic(ItemStack s) { String k = kind(s); return k.equals("magic") || k.equals("frost"); }
    public static boolean isMasterwork(ItemStack s) { return Treat.quality(s) >= 3; }

    /** Round 61: the brew.9 magic coffees (drawn by art9.py). */
    static final Set<String> MAGIC = Set.of("arcane_espresso", "ristretto_elixir", "cinder_roast", "thunderhead_shot",
            "bloodmoon_ristretto", "mana_mocha", "wildwood_mocha", "abyssal_black_brew", "evokers_cortado", "sanctified_macchiato",
            "moonlit_mana_latte", "archmages_latte", "phoenix_flat_white", "wyrmfire_espresso", "golems_grind",
            "starfall_cappuccino", "spellweavers_mocha", "shadowstep_brew", "runic_cold_foam", "fairy_ring_frappe",
            "sirens_sea_salt_latte", "chronomancers_cold_brew");

    /** A player drinks a café drink near a penguin: it turns to watch. A coffee earns an approving hop; one of her teas,
     *  petals and a little heart over the penguin. */
    @SubscribeEvent static void drank(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof Player p) || !(p.level() instanceof ServerLevel w)) return;
        if (Treat.quality(e.getItem()) >= 3) cheer(w, p);
        if (!(e.getItem().getItem() instanceof Treat)) return;
        Mob m = null;
        for (Mob o : near(w, p.blockPosition(), 5)) if (!RUNS.containsKey(o) && (m == null || o.distanceToSqr(p) < m.distanceToSqr(p))) m = o;
        if (m == null) return;
        look(m, p.getX(), p.getEyeY(), p.getZ());
        double top = m.getY() + m.getBbHeight() + 0.3;
        switch (kind(e.getItem())) {
            case "hers" -> {
                w.sendParticles(ParticleTypes.CHERRY_LEAVES, m.getX(), top, m.getZ(), 5, 0.3, 0.1, 0.3, 0);
                w.sendParticles(ParticleTypes.HEART, m.getX(), top + 0.1, m.getZ(), 1, 0.1, 0.05, 0.1, 0);
            }
            case "tea" -> w.sendParticles(ParticleTypes.CHERRY_LEAVES, m.getX(), top, m.getZ(), 3, 0.3, 0.1, 0.3, 0);
            case "magic" -> {   // round 61: a magic coffee: the penguin's eyes go wide, runes drift to it and it chirps
                flipper(m);
                w.sendParticles(ParticleTypes.ENCHANT, m.getX(), top - 0.2, m.getZ(), 12, 0.35, 0.3, 0.35, 0.4);
                w.playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.35F, 1.7F);
            }
            case "frost" -> {   // his Frostpeak Frappé: a shiver and a puff of snow
                flipper(m);
                hop(m);
                w.sendParticles(ParticleTypes.SNOWFLAKE, m.getX(), top - 0.1, m.getZ(), 8, 0.3, 0.15, 0.3, 0.01);
                w.playSound(null, m.blockPosition(), SoundEvents.POWDER_SNOW_STEP, SoundSource.NEUTRAL, 0.5F, 1.4F);
            }
            default -> {
                if (!Treat.isCoffee(e.getItem())) return;
                hop(m);
                w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), top, m.getZ(), 3, 0.2, 0.1, 0.2, 0);
            }
        }
    }

    /** round 47: a penguin standing at the table in the rain shakes the water off its flippers now and then. */
    static void shake(ServerLevel w, BlockPos pos) {
        if (!w.isRaining()) return;
        for (Mob m : near(w, pos, 3)) {
            if (RUNS.containsKey(m) || !w.isRainingAt(m.blockPosition().above())) continue;
            flipper(m);
            w.sendParticles(ParticleTypes.SPLASH, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 10, m.getBbWidth() * 0.6, 0.15, m.getBbWidth() * 0.6, 0.1);
            w.playSound(null, m.blockPosition(), SoundEvents.WOLF_SHAKE, SoundSource.NEUTRAL, 0.3F, 1.7F);
            return;
        }
    }

    /** round 51: the café at night: while a penguin keeps a stocked table after dark, warm specks of light rise off
     *  the cups like a lantern's glow, and now and then the barista nods off for a moment and gives a sleepy yawn. */
    static void night(ServerLevel w, BlockPos pos, long k) {
        if (!w.isNight()) return;
        List<Mob> ps = near(w, pos, 3);
        if (ps.isEmpty()) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.05, z = pos.getZ() + 0.5;
        w.sendParticles(ParticleTypes.WAX_ON, x, y + 0.15, z, 2, 0.22, 0.08, 0.22, 0.02);
        if ((k + pos.asLong()) % 24 != 0) return;
        for (Mob m : ps) {
            if (RUNS.containsKey(m) || !barista(m, w.getGameTime())) continue;
            m.setXRot(25);                      // the head droops
            m.getLookControl().setLookAt(m.getX(), m.getY() - 1, m.getZ());
            w.playSound(null, m.blockPosition(), SoundEvents.FOX_SLEEP, SoundSource.NEUTRAL, 0.35F, 1.6F);
            w.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 1, 0.05, 0.02, 0.05, 0.005);
            return;
        }
    }

    /** round 47: a player pours a cup from a pot with a penguin beside it: the penguin watches the pour and cheers. */
    static void poured(ServerLevel w, BlockPos pos, Player p) {
        for (Mob m : near(w, pos, 3)) {
            if (RUNS.containsKey(m)) continue;
            look(m, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            flipper(m);
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + m.getBbHeight() + 0.25, m.getZ(), 3, 0.2, 0.1, 0.2, 0);
            return;
        }
    }

    /** A player walks up to the table: the nearest penguin at it turns, waves and hops. */
    private static final Map<Player, Long> GREETED = new WeakHashMap<>();
    static boolean greet(ServerLevel w, BlockPos pos) {
        long now = w.getGameTime();
        Vec3 c = Vec3.atCenterOf(pos);
        for (Player p : w.players()) {
            if (p.isSpectator() || p.distanceToSqr(c) > 16) continue;
            Long last = GREETED.get(p);
            if (last != null && now - last < 1800 && now >= last) continue;
            List<Mob> ps = near(w, pos, 2.5);
            if (ps.isEmpty()) return false;
            Mob m = ps.get(0);
            if (RUNS.containsKey(m)) return false;
            GREETED.put(p, now);
            look(m, p.getX(), p.getEyeY(), p.getZ());
            flipper(m);
            hop(m);
            w.playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.5F, 1.9F);
            w.sendParticles(ParticleTypes.NOTE, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 1, 0, 0, 0, w.random.nextDouble());
            return true;
        }
        return false;
    }

    /** Now and then a barista wipes its table down: a flipper swish across the cloth, a soft brush. */
    static void tidy(ServerLevel w, BlockPos pos) {
        long now = w.getGameTime();
        for (Mob m : near(w, pos, 2.5)) {
            if (RUNS.containsKey(m) || !barista(m, now)) continue;
            look(m, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            flipper(m);
            w.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 0.35F, 1.3F);
            for (int i = 0; i < 3; i++)
                w.sendParticles(ParticleTypes.POOF, pos.getX() + 0.25 + i * 0.25, pos.getY() + 1.05, pos.getZ() + 0.5 + (w.random.nextDouble() - 0.5) * 0.4, 1, 0, 0.01, 0, 0.005);
            return;
        }
    }

    // ------------------------------------------------------------------ the cup in the flipper (drawn by the client)
    /** The cup a penguin carries (empty: it set it down). */
    public record Carry(int entity, ItemStack cup) implements CustomPacketPayload {
        public static final Type<Carry> TYPE = new Type<>(PenguinCafe.id("carry"));
        static final StreamCodec<RegistryFriendlyByteBuf, Carry> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Carry::entity, ItemStack.OPTIONAL_STREAM_CODEC, Carry::cup, Carry::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void carry(Mob m, ItemStack cup) { PacketDistributor.sendToPlayersTrackingEntity(m, new Carry(m.getId(), cup)); }

    @EventBusSubscriber(modid = PenguinCafe.ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Net {
        private Net() { }
        @SubscribeEvent static void payloads(RegisterPayloadHandlersEvent e) {
            e.registrar("1").optional().playToClient(Carry.TYPE, Carry.CODEC,
                    (p, c) -> c.enqueueWork(() -> dev.penguincafe.client.CarryClient.got(p.entity(), p.cup())));
        }
    }
}
