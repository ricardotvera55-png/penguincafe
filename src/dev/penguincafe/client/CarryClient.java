package dev.penguincafe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.penguincafe.PenguinCafe;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * brew.6: the cup a barista penguin carries to the café table, drawn held out in front of its chest at flipper height,
 * swaying with its waddle and steaming. Drawn after the entities, whatever renders the penguin itself (Penguin Pals'
 * model is not ours to change), so it never depends on the penguin's model having a hand.
 */
@EventBusSubscriber(modid = PenguinCafe.ID, value = Dist.CLIENT)
public final class CarryClient {
    private CarryClient() { }

    private static final net.minecraft.core.particles.DustParticleOptions GOLD =   // round 69: the same gold as the Masterwork look
            new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.84F, 0.32F), 0.6F);
    private static final Int2ObjectMap<ItemStack> HELD = new Int2ObjectOpenHashMap<>();

    public static void got(int entity, ItemStack cup) {
        if (cup.isEmpty()) HELD.remove(entity);
        else HELD.put(entity, cup);
    }

    /** Where the cup is: in front of the body, a little over half its height. */
    static Vec3 cup(LivingEntity e, float pt) {
        float yaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
        double reach = e.getBbWidth() * 0.5 + 0.12;
        double x = Mth.lerp(pt, e.xo, e.getX()) - Mth.sin(yaw * Mth.DEG_TO_RAD) * reach;
        double z = Mth.lerp(pt, e.zo, e.getZ()) + Mth.cos(yaw * Mth.DEG_TO_RAD) * reach;
        double y = Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.52;
        return new Vec3(x, y, z);
    }

    @SubscribeEvent static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || HELD.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        var lv = mc.level;
        if (lv == null) { HELD.clear(); return; }
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        var it = HELD.int2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            if (!(lv.getEntity(en.getIntKey()) instanceof LivingEntity le) || le.isRemoved()) { it.remove(); continue; }
            Vec3 at = cup(le, pt);
            float yaw = Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot);
            float t = le.tickCount + pt;
            float walk = Math.min(1F, le.walkAnimation.speed(pt) * 2F);
            ps.pushPose();
            ps.translate(at.x - cam.x, at.y - cam.y + Math.abs(Mth.sin(t * 0.45F)) * 0.035 * walk, at.z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(180F - yaw));
            ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.45F) * 6F * walk));   // it sways with the waddle
            ps.scale(0.42F, 0.42F, 0.42F);
            int light = LevelRenderer.getLightColor(lv, BlockPos.containing(at));
            mc.getItemRenderer().renderStatic(en.getValue(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, lv, en.getIntKey());
            ps.popPose();
        }
        buf.endBatch();
    }

    /** Steam off the carried cup. */
    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var lv = Minecraft.getInstance().level;
        if (lv == null || HELD.isEmpty() || Minecraft.getInstance().isPaused()) return;
        for (var en : HELD.int2ObjectEntrySet()) {
            if (!(lv.getEntity(en.getIntKey()) instanceof LivingEntity le) || (le.tickCount + en.getIntKey()) % 5 != 0) continue;
            Vec3 at = cup(le, 1F);
            lv.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y + 0.18, at.z, 0, 0.02, 0);
            ItemStack s = en.getValue();
            if (dev.penguincafe.PenguinBarista.isMagic(s))           // round 64: a magic coffee trails runes
                lv.addParticle(ParticleTypes.ENCHANT, at.x, at.y + 0.5, at.z, (lv.random.nextDouble() - 0.5) * 0.6, -0.4, (lv.random.nextDouble() - 0.5) * 0.6);
            if (dev.penguincafe.PenguinBarista.isMasterwork(s) && (le.tickCount / 5) % 2 == 0)   // and a Masterwork cup glints
                lv.addParticle(GOLD, at.x + (lv.random.nextDouble() - 0.5) * 0.2, at.y + 0.1, at.z + (lv.random.nextDouble() - 0.5) * 0.2, 0, 0.01, 0);
        }
    }
}
