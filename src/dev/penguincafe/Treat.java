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
    private final List<java.util.function.Supplier<MobEffectInstance>> extra = new ArrayList<>();
    Consumer<ServerPlayer> after = p -> { };

    Treat(Properties p, boolean drink, boolean coffee, int perkTicks, float mana, String... lines) {
        super(p);
        this.drink = drink;
        this.coffee = coffee;
        this.perkTicks = perkTicks;
        this.mana = mana;
        this.lines = List.of(lines);
    }

    Treat with(Holder<MobEffect> e, int ticks, int amp) { extra.add(() -> new MobEffectInstance(e, ticks, amp)); return this; }
    Treat then(Consumer<ServerPlayer> c) { after = c; return this; }

    @Override public UseAnim getUseAnimation(ItemStack s) { return drink ? UseAnim.DRINK : UseAnim.EAT; }
    @Override public SoundEvent getDrinkingSound() { return SoundEvents.GENERIC_DRINK; }
    @Override public SoundEvent getEatingSound() { return drink ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT; }

    @Override public ItemStack finishUsingItem(ItemStack s, Level w, LivingEntity e) {
        if (!w.isClientSide && e instanceof ServerPlayer p) {
            for (var x : extra) p.addEffect(x.get());
            if (coffee) {
                if (perkTicks > 0) p.addEffect(new MobEffectInstance(CafeEffects.PERKED_UP, perkTicks, 0));
                countCup(p);
            }
            if (mana > 0) Mana.add(p, mana);
            after.accept(p);
        }
        return super.finishUsingItem(s, w, e);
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
        for (String l : lines) t.add(Component.literal(l).withStyle(ChatFormatting.GRAY));
        if (coffee && perkTicks > 0) t.add(Component.literal("Perked Up " + perkTicks / 1200 + ":" + String.format("%02d", perkTicks / 20 % 60)
                + " (faster digging and swings)").withStyle(ChatFormatting.BLUE));
        if (mana > 0) t.add(Component.literal("Restores " + (int) mana + " mana").withStyle(ChatFormatting.AQUA));
        if (coffee) t.add(Component.literal("More than three coffees in five minutes gives the Jitters.").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** The player is holding a drink of this kind? (The café table only takes coffee.) */
    static boolean isCoffee(ItemStack s) { return s.getItem() instanceof Treat t && t.coffee && t.drink; }

    static void flavour(Player p, String msg) { p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), false); }
}
