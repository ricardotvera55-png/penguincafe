package dev.penguincafe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Every coffee food and drink. A drink is sipped (drinking sound, bottle or cup back); coffee ones give Perked Up and count
 * towards the Jitters (more than three coffees inside five minutes). Some restore Iron's mana, some run a little extra
 * on the server (the Ristretto's crash, the Tasseography cup).
 */
public class Treat extends Item {
    final boolean drink, coffee;
    final int perkTicks;
    final float mana;
    final List<String> lines;
    private record Fx(Holder<MobEffect> effect, int ticks, int amp) { }
    private final List<Fx> extra = new ArrayList<>(), fine = new ArrayList<>(), master = new ArrayList<>();
    /** brew.2: a Fine (or better) Ristretto Elixir wears off without the Jitters. */
    boolean smoothWhenFine;
    Consumer<ServerPlayer> after = p -> { };

    Treat(Properties p, boolean drink, boolean coffee, int perkTicks, float mana, String... lines) {
        super(p);
        this.drink = drink;
        this.coffee = coffee;
        this.perkTicks = perkTicks;
        this.mana = mana;
        this.lines = List.of(lines);
    }

    Treat with(Holder<MobEffect> e, int ticks, int amp) { extra.add(new Fx(e, ticks, amp)); return this; }
    /** brew.2: what a penguin's Fine brew (quality 2+) adds. */
    Treat fine(Holder<MobEffect> e, int ticks, int amp) { fine.add(new Fx(e, ticks, amp)); return this; }
    /** brew.2: what a penguin's Masterwork brew (quality 3) adds on top. */
    Treat master(Holder<MobEffect> e, int ticks, int amp) { master.add(new Fx(e, ticks, amp)); return this; }
    Treat smooth() { smoothWhenFine = true; return this; }

    // ------------------------------------------------------------------ brew.2: quality and his cups
    /** brew.2 (his "the coffee is more powerful"): every café drink and dish lasts a quarter longer and gives a quarter more
     *  mana, for everyone (the effects themselves were raised in CafeEffects). */
    static final double POTENCY = 1.25;

    static final String[] QUALITY = {"", "Good", "Fine", "Masterwork"};
    /** 0 = made by hand; 1-3 = a penguin Barista's brew (Penguin Pals writes penguincafe_quality and penguincafe_brewer). */
    static int quality(ItemStack s) {
        CompoundTag t = data(s);
        return t == null ? 0 : Math.max(0, Math.min(3, t.getInt("penguincafe_quality")));
    }
    static String brewer(ItemStack s) {
        CompoundTag t = data(s);
        return t == null ? "" : t.getString("penguincafe_brewer");
    }

    /** brew.3: read the stack's custom data without copying it (tooltips and item frames ask every frame). */
    @SuppressWarnings("deprecation")
    static CompoundTag data(ItemStack s) {
        var d = s.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return d == null ? null : d.getUnsafe();
    }

    /** brew.3: a penguin's brew wears its quality in its name's colour: Good green, Fine aqua, Masterwork gold. */
    static final ChatFormatting[] TIER = {null, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.GOLD};
    @Override public Component getName(ItemStack s) {
        Component n = super.getName(s);
        int q = quality(s);
        return q > 0 ? n.copy().withStyle(TIER[q]) : n;
    }

    /** brew.3: a penguin's Masterwork cup shimmers like an enchanted item. */
    @Override public boolean isFoil(ItemStack s) { return quality(s) >= 3 || super.isFoil(s); }

    private static MobEffectInstance make(Fx x, double longer, int stronger) {
        boolean cafe = x.effect().value().isBeneficial();   // brew.9: a Masterwork cup raises every good effect a level, not only the café's own
        // no swirls round the drinker (a coffee drinker carries several at once; in first person they sit on the camera)
        return new MobEffectInstance(x.effect(), (int) Math.round(x.ticks() * longer), x.amp() + (cafe ? stronger : 0), false, false, true);
    }
    Treat then(Consumer<ServerPlayer> c) { after = c; return this; }

    @Override public UseAnim getUseAnimation(ItemStack s) { return drink ? UseAnim.DRINK : UseAnim.EAT; }
    @Override public SoundEvent getDrinkingSound() { return SoundEvents.GENERIC_DRINK; }
    @Override public SoundEvent getEatingSound() { return drink ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT; }

    /** brew.9: a Masterwork cup holds two sips; the first leaves it half full. */
    static boolean halfFull(ItemStack s) {
        CompoundTag t = data(s);
        return t != null && t.getBoolean("penguincafe_half");
    }

    @Override public ItemStack finishUsingItem(ItemStack s, Level w, LivingEntity e) {
        ItemStack again = ItemStack.EMPTY;
        if (!w.isClientSide && e instanceof ServerPlayer p && drink && quality(s) >= 3 && !halfFull(s)) {
            again = s.copyWithCount(1);
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, again,
                    t -> t.putBoolean("penguincafe_half", true));
        }
        if (!w.isClientSide && e instanceof ServerPlayer p) {
            int q = quality(s);
            double longer = (1 + 0.2 * q) * POTENCY;
            int stronger = q >= 3 ? 1 : 0;
            for (var x : extra) p.addEffect(make(x, longer, stronger));
            if (q >= 2) for (var x : fine) p.addEffect(make(x, longer, stronger));
            if (q >= 3) for (var x : master) p.addEffect(make(x, longer, stronger));
            if (smoothWhenFine) {
                if (q >= 2) p.getPersistentData().putBoolean("penguincafe_smooth", true);
                else p.getPersistentData().remove("penguincafe_smooth");
            }
            if (coffee) {
                if (perkTicks > 0) p.addEffect(make(new Fx(CafeEffects.PERKED_UP, perkTicks, 0), longer, stronger));
                if (q < 3) countCup(p);   // a Masterwork cup never counts towards the Jitters
            }
            if (mana > 0) Mana.add(p, (float) (mana * (1 + 0.25 * q) * POTENCY));
            levelBonus(p, q);
            Powers.Power pw = q >= 3 ? Powers.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath()) : null;
            if (pw != null) {   // brew.9: this drink's own Masterwork power
                pw.use().accept(p);
                p.displayClientMessage(Component.literal("Masterwork power: " + pw.name() + "!").withStyle(ChatFormatting.GOLD), true);
            }
            after.accept(p);
            burst(p, q);
        }
        ItemStack left = super.finishUsingItem(s, w, e);
        if (!again.isEmpty() && e instanceof ServerPlayer p) {   // the second sip goes back in the hand (or the bag)
            p.displayClientMessage(Component.literal("A Masterwork cup: there's still half left.").withStyle(ChatFormatting.GOLD), true);
            if (p.getAbilities().instabuild) return left;
            // the cup isn't empty yet, so no bottle back for this sip
            if (left.isEmpty() || left.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) return again;
            p.getInventory().clearOrCountMatchingItems(x -> x.is(net.minecraft.world.item.Items.GLASS_BOTTLE), 1, p.inventoryMenu.getCraftSlots());
            if (!p.getInventory().add(again)) p.drop(again, false);
            return left;
        }
        return left;
    }

    /** brew.4: more for a better Barista. Good (1+): a little more food. Fine (2+): a coffee settles the Jitters instead of
     *  feeding them. Masterwork (3): brew.9 (his "masterwork should have something more than just share on 8 blocks"):
     *  it cleanses harmful effects, Inspires (all spells and blows +10%, mana back faster), gives back a quarter of the
     *  mana pool and 4 hearts at once, holds a second sip, and shares all its main effects at half length with the other
     *  players within 8 blocks. */
    static final double SHARE_RANGE = 8;
    private void levelBonus(ServerPlayer p, int q) {
        if (q >= 1) p.getFoodData().eat(q, 0.1F * q);
        if (q >= 2 && coffee && p.hasEffect(CafeEffects.JITTERS)) {
            p.removeEffect(CafeEffects.JITTERS);
            p.displayClientMessage(Component.literal("A well-made cup: the Jitters settle.").withStyle(ChatFormatting.AQUA), true);
        }
        if (q >= 3) {
            for (MobEffectInstance i : List.copyOf(p.getActiveEffects()))   // a cleansing sip
                if (!i.getEffect().value().isBeneficial()) p.removeEffect(i.getEffect());
            p.addEffect(new MobEffectInstance(CafeEffects.INSPIRED, (int) Math.round(6000 * POTENCY), 0, false, false, true));
            p.heal(8);
            var max = CafeEffects.attr("irons_spellbooks:max_mana");
            Mana.add(p, (float) ((p.getAttributes().hasAttribute(max) ? p.getAttributeValue(max) : 100) * 0.25));
        }
        if (q >= 3 && !extra.isEmpty()) {
            for (ServerPlayer o : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(SHARE_RANGE))) {
                if (o == p) continue;
                for (Fx main : extra) o.addEffect(make(new Fx(main.effect(), main.ticks() / 2, main.amp()), POTENCY, 0));
                o.displayClientMessage(Component.literal(p.getName().getString() + " shares a Masterwork cup with you.").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    /** brew.3: a small ring of the drink's colour at the drinker's waist (below the camera in first person), gold sparks
     *  for a Masterwork cup. Plain kitchen drinks stay quiet. */
    private void burst(ServerPlayer p, int q) {
        var w = p.serverLevel();
        Fx main = extra.isEmpty() ? null : extra.get(0);
        if (main != null && main.effect().value() instanceof CafeEffects.Fx) {
            int col = main.effect().value().getColor();
            var dust = new net.minecraft.core.particles.DustParticleOptions(
                    new org.joml.Vector3f((col >> 16 & 255) / 255F, (col >> 8 & 255) / 255F, (col & 255) / 255F), 0.8F);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                w.sendParticles(dust, p.getX() + Math.cos(a) * 0.55, p.getY() + 0.75, p.getZ() + Math.sin(a) * 0.55, 1, 0, 0.05, 0, 0.01);
            }
        }
        if (q >= 3) {
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON, p.getX(), p.getY() + 0.9, p.getZ(), 8, 0.35, 0.25, 0.35, 0.02);
            w.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.6F);
        }
    }

    /** CD7: the Jitters after a fourth coffee inside five minutes. */
    static void countCup(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        long now = p.level().getGameTime();
        ListTag old = d.getList("penguincafe_cups", Tag.TAG_LONG), kept = new ListTag();
        for (Tag t : old) if (t instanceof LongTag l && now - l.getAsLong() < 6000 && now >= l.getAsLong()) kept.add(l);
        kept.add(LongTag.valueOf(now));
        d.put("penguincafe_cups", kept);
        if (kept.size() > 3) {
            p.addEffect(new MobEffectInstance(CafeEffects.JITTERS, 900, 0));
            p.displayClientMessage(Component.literal("One coffee too many: the Jitters.").withStyle(ChatFormatting.GOLD), true);
        }
    }

    @Override public void appendHoverText(ItemStack s, Item.TooltipContext c, List<Component> t, TooltipFlag f) {
        int q = quality(s);
        if (q > 0) {
            String who = brewer(s);
            t.add(Component.literal("★".repeat(q)).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("☆".repeat(3 - q)).withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" " + QUALITY[q] + " brew" + (who.isEmpty() ? "" : " by " + who)).withStyle(TIER[q])));
        }
        for (String l : lines) t.add(Component.literal(l).withStyle(ChatFormatting.GRAY));
        if (q > 0) t.add(Component.literal("Lasts " + (20 * q) + "% longer" + (mana > 0 ? ", " + (25 * q) + "% more mana" : "")
                + (q >= 3 ? ", every effect one level stronger" : "")).withStyle(ChatFormatting.YELLOW));
        if (!fine.isEmpty() || smoothWhenFine) t.add(bonus("Fine", fine, q >= 2, smoothWhenFine ? "no Jitters after" : null));
        if (!master.isEmpty()) t.add(bonus("Masterwork", master, q >= 3, null));
        if (coffee && q >= 3) t.add(Component.literal("Masterwork: never counts towards the Jitters").withStyle(ChatFormatting.YELLOW));
        if (q >= 1) t.add(Component.literal("Barista's bonus: +" + q + " food").withStyle(ChatFormatting.YELLOW));
        if (coffee) t.add(Component.literal("Fine brew: settles the Jitters").withStyle(q >= 2 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
        ChatFormatting mw = q >= 3 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY;
        Powers.Power pw = Powers.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath());
        if (pw != null) t.add(Component.literal("Masterwork power, " + pw.name() + ": " + pw.text()).withStyle(q >= 3 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        t.add(Component.literal("Masterwork: Inspired, cleanses harmful effects, +4 hearts and a quarter of your mana at once").withStyle(mw));
        if (drink) t.add(Component.literal(q >= 3 && halfFull(s) ? "Masterwork: half full (the last sip)" : "Masterwork: two sips in one cup").withStyle(mw));
        if (!extra.isEmpty()) t.add(Component.literal("Masterwork: all its main effects shared with players within " + (int) SHARE_RANGE + " blocks").withStyle(mw));
        int perk = (int) Math.round(perkTicks * POTENCY);
        if (coffee && perkTicks > 0) t.add(Component.literal("Perked Up " + perk / 1200 + ":" + String.format("%02d", perk / 20 % 60)
                + " (faster digging and swings)").withStyle(ChatFormatting.BLUE));
        if (mana > 0) t.add(Component.literal("Restores " + (int) Math.round(mana * POTENCY * (1 + 0.25 * q)) + " mana").withStyle(ChatFormatting.AQUA));
        if (coffee) t.add(Component.literal("More than three coffees in five minutes gives the Jitters.").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static Component bonus(String tier, List<Fx> list, boolean has, String more) {
        StringBuilder b = new StringBuilder(tier + " brew: ");
        boolean first = true;
        for (Fx x : list) {
            if (!first) b.append(", ");
            first = false;
            b.append(x.effect().value().getDisplayName().getString());
            if (x.amp() > 0) b.append(" ").append(x.amp() + 1);
        }
        if (more != null) b.append(first ? "" : ", ").append(more);
        return Component.literal(b.toString()).withStyle(has ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY);
    }

    /** The player is holding a drink of this kind? (The café table only takes coffee.) */
    static boolean isCoffee(ItemStack s) { return s.getItem() instanceof Treat t && t.coffee && t.drink; }

    static void flavour(Player p, String msg) { p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), false); }
}
