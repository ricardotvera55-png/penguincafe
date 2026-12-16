package dev.penguincafe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.penguincafe.CafeEffects;
import dev.penguincafe.CafeTable;
import dev.penguincafe.PenguinCafe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client side: the cups on the café table, the Jitters' shaky view, the Espresso Ink line on a scroll. */
public final class CafeClient {
    private CafeClient() { }

    @EventBusSubscriber(modid = PenguinCafe.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Mod {
        private Mod() { }
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(PenguinCafe.CAFE_TILE.get(), TableCups::new);
        }
        /** The coffees' colours in the Alchemist Cauldron. */
        @SubscribeEvent static void fluids(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) {
            for (var l : dev.penguincafe.CafeFluids.ALL.values())
                e.registerFluidType(new io.redspace.ironsspellbooks.fluids.SimpleTintedClientFluidType(
                        net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_still"), l.color()), l.type().get());
        }
    }

    @EventBusSubscriber(modid = PenguinCafe.ID, value = Dist.CLIENT)
    public static final class Game {
        private Game() { }

        /** CD7 Jitters: the view trembles a little. Own tick counter (the client's game clock jumps). */
        private static int t;
        @SubscribeEvent static void shake(ViewportEvent.ComputeCameraAngles e) {
            var p = Minecraft.getInstance().player;
            if (p == null || !p.hasEffect(CafeEffects.JITTERS)) return;
            t++;
            float a = 0.35F;
            e.setYaw(e.getYaw() + (float) Math.sin(t * 1.7) * a);
            e.setPitch(e.getPitch() + (float) Math.cos(t * 2.3) * a);
        }

        @SubscribeEvent static void tooltip(ItemTooltipEvent e) {
            CustomData d = e.getItemStack().get(DataComponents.CUSTOM_DATA);
            if (d != null && d.copyTag().getBoolean("penguincafe_espresso_ink"))
                e.getToolTip().add(Component.literal("Written in Espresso Ink: casts faster while held").withStyle(ChatFormatting.GOLD));
        }
    }

    /** Up to four of the table's cups, standing on its top. */
    static final class TableCups implements BlockEntityRenderer<CafeTable.Tile> {
        TableCups(BlockEntityRendererProvider.Context c) { }

        private static final float[][] SPOTS = {{0.3F, 0.3F}, {0.7F, 0.3F}, {0.3F, 0.7F}, {0.7F, 0.7F}};

        @Override public void render(CafeTable.Tile be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            var ir = Minecraft.getInstance().getItemRenderer();
            int shown = 0;
            for (int i = 0; i < be.cups.getSlots() && shown < 4; i++) {
                ItemStack s = be.cups.getStackInSlot(i);
                if (s.isEmpty()) continue;
                float[] at = SPOTS[shown++];
                ps.pushPose();
                ps.translate(at[0], 1.0 + 0.12, at[1]);
                ps.mulPose(Axis.YP.rotationDegrees(45 + 90 * shown));
                ps.scale(0.38F, 0.38F, 0.38F);
                ir.renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buf, be.getLevel(), (int) be.getBlockPos().asLong() + i);
                ps.popPose();
            }
        }
    }
}
