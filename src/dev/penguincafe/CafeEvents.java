package dev.penguincafe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The café's game-side hooks. */
@EventBusSubscriber(modid = PenguinCafe.ID)
public final class CafeEvents {
    private CafeEvents() { }

    static final ResourceLocation COFFEE_CROP = ResourceLocation.parse("pamhc2crops:pamcoffeebeancrop");
    static final ResourceLocation RICH_FARMLAND = ResourceLocation.parse("farmersdelight:rich_soil_farmland");
    static final ResourceLocation RICH_SOIL = ResourceLocation.parse("farmersdelight:rich_soil");
    static final ResourceLocation INK_BONUS = PenguinCafe.id("espresso_ink");

    /** CD1: Pam's coffee grows faster on Farmer's Delight's Rich Soil (a third of the slow ticks grow it anyway). */
    @SubscribeEvent static void grow(CropGrowEvent.Pre e) {
        if (e.getResult() != CropGrowEvent.Pre.Result.DEFAULT) return;
        if (!BuiltInRegistries.BLOCK.getKey(e.getState().getBlock()).equals(COFFEE_CROP)) return;
        Block below = e.getLevel().getBlockState(e.getPos().below()).getBlock();
        ResourceLocation b = BuiltInRegistries.BLOCK.getKey(below);
        if ((b.equals(RICH_FARMLAND) || b.equals(RICH_SOIL)) && e.getLevel().getRandom().nextInt(3) == 0) e.setResult(CropGrowEvent.Pre.Result.GROW);
    }

    /** CM4: when the Ristretto wears off, the crash. */
    @SubscribeEvent static void expired(MobEffectEvent.Expired e) {
        MobEffectInstance i = e.getEffectInstance();
        if (i != null && i.getEffect().is(CafeEffects.RISTRETTO_RUSH) && e.getEntity() instanceof ServerPlayer p) {
            if (p.getPersistentData().getBoolean("penguincafe_smooth")) p.getPersistentData().remove("penguincafe_smooth");   // a Fine brew
            else p.addEffect(new MobEffectInstance(CafeEffects.JITTERS, 1200, 0));
        }
    }

    /** CM3: a scroll written over in Espresso Ink, held in either hand, casts faster (Iron's Cast Time Reduction). */
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        var holder = CafeEffects.attr("irons_spellbooks:cast_time_reduction");
        if (!p.getAttributes().hasAttribute(holder)) return;
        AttributeInstance a = p.getAttribute(holder);
        if (a == null) return;
        boolean inked = CafeRecipes.inked(p.getMainHandItem()) || CafeRecipes.inked(p.getOffhandItem());
        boolean has = a.hasModifier(INK_BONUS);
        if (inked && !has) a.addTransientModifier(new AttributeModifier(INK_BONUS, 0.35, AttributeModifier.Operation.ADD_VALUE));
        else if (!inked && has) a.removeModifier(INK_BONUS);
    }
}
