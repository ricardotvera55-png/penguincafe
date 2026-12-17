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

        /** CD7 Jitters: the view trembles a little. Own tick counter (the client's game clock jumps); brew.3: timed by ticks
         *  plus the frame's partial tick, so the tremble is the same speed at 60 or 140 FPS (it was counted per frame). */
        private static int ticks;
        @SubscribeEvent static void clientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) { ticks++; }
        @SubscribeEvent static void shake(ViewportEvent.ComputeCameraAngles e) {
            var p = Minecraft.getInstance().player;
            if (p == null || !p.hasEffect(CafeEffects.JITTERS)) return;
            double t = (ticks + e.getPartialTick()) * 0.9;
            float a = 0.35F;
            e.setYaw(e.getYaw() + (float) (Math.sin(t * 1.7) + 0.4 * Math.sin(t * 4.1)) * a);
            e.setPitch(e.getPitch() + (float) (Math.cos(t * 2.3) + 0.4 * Math.cos(t * 3.7)) * a);
        }

        @SubscribeEvent static void tooltip(ItemTooltipEvent e) {
            CustomData d = e.getItemStack().get(DataComponents.CUSTOM_DATA);
            if (d != null && d.copyTag().getBoolean("penguincafe_espresso_ink"))
                e.getToolTip().add(Component.literal("Written in Espresso Ink: casts faster while held").withStyle(ChatFormatting.GOLD));
        }
    }

    /** All eight of the table's cups standing on its top, each always in its own place (brew.3: a cup no longer jumps
     *  to another spot when one is taken), facing out from the middle. Light is read from the block above the table,
     *  where the cups stand (the table's own block is dark inside). */
    static final class TableCups implements BlockEntityRenderer<CafeTable.Tile> {
        TableCups(BlockEntityRendererProvider.Context c) { }

        private static final float[][] SPOTS = {{0.25F, 0.25F}, {0.75F, 0.25F}, {0.25F, 0.75F}, {0.75F, 0.75F},
                {0.5F, 0.18F}, {0.82F, 0.5F}, {0.5F, 0.82F}, {0.18F, 0.5F}};

        @Override public void render(CafeTable.Tile be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            var lv = be.getLevel();
            if (lv == null) return;
            var ir = Minecraft.getInstance().getItemRenderer();
            int above = net.minecraft.client.renderer.LevelRenderer.getLightColor(lv, be.getBlockPos().above());
            for (int i = 0; i < be.cups.getSlots() && i < SPOTS.length; i++) {
                ItemStack s = be.cups.getStackInSlot(i);
                if (s.isEmpty()) continue;
                float[] at = SPOTS[i];
                ps.pushPose();
                ps.translate(at[0], 1.0 + 0.1, at[1]);
                ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(at[0] - 0.5F, at[1] - 0.5F)) + 180F));
                ps.scale(0.32F, 0.32F, 0.32F);
                ir.renderStatic(s, ItemDisplayContext.FIXED, above, overlay, ps, buf, lv, (int) be.getBlockPos().asLong() + i);
                ps.popPose();
            }
            till(be, ps, buf, above, overlay);
        }

        // brew.3: the till's emeralds lie flat in the middle of the cloth, one to three by how full it is
        private static final ItemStack EMERALD = new ItemStack(net.minecraft.world.item.Items.EMERALD);
        static void till(CafeTable.Tile be, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            int n = be.till() <= 0 ? 0 : be.till() < 8 ? 1 : be.till() < 24 ? 2 : 3;
            var ir = Minecraft.getInstance().getItemRenderer();
            for (int k = 0; k < n; k++) {
                ps.pushPose();
                ps.translate(0.5 + (k - 1) * 0.06, 1.005 + k * 0.012, 0.5 + (k % 2) * 0.05);
                ps.mulPose(Axis.YP.rotationDegrees(25 + 50 * k));
                ps.mulPose(Axis.XP.rotationDegrees(90));
                ps.scale(0.26F, 0.26F, 0.26F);
                ir.renderStatic(EMERALD, ItemDisplayContext.FIXED, light, overlay, ps, buf, be.getLevel(), (int) be.getBlockPos().asLong() + 31 + k);
                ps.popPose();
            }
        }

        /** The cups stand above the block: keep drawing them while only the top of the table is on screen. */
        @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(CafeTable.Tile be) {
            return new net.minecraft.world.phys.AABB(be.getBlockPos()).expandTowards(0, 0.5, 0);
        }
    }
}
