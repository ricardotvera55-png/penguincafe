package dev.penguincafe;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * CM7 Tasseography (reading fortunes in coffee grounds, as people do with Turkish coffee): flip the cup the Cezve's coffee
 * left you and read the grounds. One omen for ten minutes; you keep the glass.
 */
final class Tasseography extends Item {
    record Omen(String name, String reading, Holder<MobEffect> effect) { }

    static List<Omen> omens() {
        return List.of(
                new Omen("a Crown", "success: your spells hit harder", CafeEffects.OMEN_CROWN),
                new Omen("a Bird", "good news on the wing: you cast faster", CafeEffects.OMEN_BIRD),
                new Omen("a Fish", "plenty: more room for mana", CafeEffects.OMEN_FISH),
                new Omen("a Horseshoe", "luck: better loot and catches", CafeEffects.OMEN_HORSESHOE));
    }

    Tasseography(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level w, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (w.isClientSide) return InteractionResultHolder.success(s);
        List<Omen> all = omens();
        Omen o = all.get(w.random.nextInt(all.size()));
        p.addEffect(new MobEffectInstance(o.effect(), 12000, 0, false, false, true));
        p.displayClientMessage(Component.literal("You flip the cup and read the grounds: " + o.name() + ". That means " + o.reading() + ".")
                .withStyle(ChatFormatting.GOLD), false);
        w.playSound(null, p.blockPosition(), SoundEvents.DECORATED_POT_HIT, SoundSource.PLAYERS, 0.7F, 1.6F);
        ((ServerLevel) w).sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.4, p.getZ(), 30, 0.4, 0.4, 0.4, 0.6);
        s.consume(1, p);
        Brewer.give(p, new ItemStack(Items.GLASS_BOTTLE));
        p.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.consume(s);
    }

    @Override public void appendHoverText(ItemStack s, Item.TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("The grounds of a Turkish coffee. Use it: flip the cup and read your fortune.").withStyle(ChatFormatting.GRAY));
        t.add(Component.literal("Crown: spell power. Bird: faster casting. Fish: more mana. Horseshoe: luck. (10 min)").withStyle(ChatFormatting.DARK_AQUA));
    }
}
