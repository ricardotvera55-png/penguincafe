package dev.penguincafe;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Iron's mana: adds some, never past the player's Max Mana, and tells their screen. */
final class Mana {
    private Mana() { }

    static void add(ServerPlayer p, float amount) {
        try {
            MagicData md = MagicData.getPlayerMagicData(p);
            var max = CafeEffects.attr("irons_spellbooks:max_mana");
            float cap = p.getAttributes().hasAttribute(max) ? (float) p.getAttributeValue(max) : 100F;
            md.setMana(Math.min(cap, Math.max(md.getMana(), md.getMana() + amount)));
            PacketDistributor.sendToPlayer(p, new SyncManaPacket(md));
        } catch (Throwable t) {
            PenguinCafe.LOG.warn("Penguin Café: could not add mana", t);
        }
    }
}
