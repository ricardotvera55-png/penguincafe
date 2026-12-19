package dev.penguincafe;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * Round 60 (visuals only): a Masterwork cup or dish feels special as it goes down. Gold light winds up round the
 * drinker from the feet to the chest for a second and a half, below the camera so first person stays clear. A dish
 * (which has no burst of its own, unlike a cup) also gets a soft bell and a few gold sparks at the waist. Nothing here
 * changes what the cup or dish does.
 */
@EventBusSubscriber(modid = PenguinCafe.ID)
public final class MasterworkLook {
    private MasterworkLook() {}

    static final int TICKS = 30;
    static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.3F), 1.0F);
    static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(1.0F, 0.95F, 0.7F), 0.5F);
    static final Map<ServerPlayer, Integer> LEFT = new WeakHashMap<>();

    @SubscribeEvent static void finish(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || Treat.quality(e.getItem()) < 3) return;
        LEFT.put(p, TICKS);
        if (!(e.getItem().getItem() instanceof Treat)) {   // a Masterwork dish
            var w = p.serverLevel();
            w.sendParticles(GOLD, p.getX(), p.getY() + 0.85, p.getZ(), 8, 0.4, 0.2, 0.4, 0.02);   // round 69: gold, not orange wax
            w.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.35F, 1.4F);
        }
    }

    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Integer left = LEFT.get(p);
        if (left == null) return;
        if (left <= 0 || !p.isAlive()) { LEFT.remove(p); return; }
        LEFT.put(p, left - 1);
        if (left % 2 != 0) return;
        double t = (TICKS - left) / (double) TICKS;          // 0 at the feet, 1 at the chest
        double y = p.getY() + 0.1 + t * 1.05;
        for (int k = 0; k < 2; k++) {
            double a = t * Math.PI * 4 + k * Math.PI;
            double r = 0.62 - t * 0.12;
            p.serverLevel().sendParticles(k == 0 ? GOLD : PALE, p.getX() + Math.cos(a) * r, y, p.getZ() + Math.sin(a) * r, 1, 0, 0.02, 0, 0);
        }
        if (left == 2) p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.15, p.getZ(), 3, 0.3, 0.05, 0.3, 0.01);
    }
}
