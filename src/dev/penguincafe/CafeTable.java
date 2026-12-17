package dev.penguincafe;

import com.mojang.serialization.MapCodec;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * CP6 the Penguin Café table. Put coffee on it (up to eight cups; a Barista penguin keeps it stocked). Working penguins
 * take their coffee break here and work faster afterwards; villagers stop by and buy a cup for an emerald (take the till
 * with an empty hand). CX2 Coffee hour: anyone within eight blocks gets their mana back faster.
 */
public final class CafeTable extends BaseEntityBlock {
    static final int CUPS = 8;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 13, 0, 16, 16, 16), Block.box(6, 0, 6, 10, 13, 10), Block.box(3, 0, 3, 13, 1, 13));

    CafeTable(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(CafeTable::new); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext c) { return SHAPE; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState s) { return new Tile(pos, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level w, BlockState s, BlockEntityType<T> t) {
        return w.isClientSide || t != PenguinCafe.CAFE_TILE.get() ? null : (lv, pos, st, be) -> ((Tile) be).tick((ServerLevel) lv, pos);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState st, Level w, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!Treat.isCoffee(held)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(w.getBlockEntity(pos) instanceof Tile t)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (w.isClientSide) return ItemInteractionResult.SUCCESS;
        ItemStack rest = t.cups.insertItem(0, held.copyWithCount(1), false);
        if (!rest.isEmpty()) { p.displayClientMessage(Component.literal("The café table is full (8 cups).").withStyle(ChatFormatting.YELLOW), true); return ItemInteractionResult.CONSUME; }
        held.consume(1, p);
        t.touched = w.getGameTime();
        w.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.6F, 1.4F);
        return ItemInteractionResult.CONSUME;
    }

    @Override protected InteractionResult useWithoutItem(BlockState st, Level w, BlockPos pos, Player p, BlockHitResult hit) {
        if (w.isClientSide) return InteractionResult.SUCCESS;
        if (!(w.getBlockEntity(pos) instanceof Tile t)) return InteractionResult.PASS;
        if (t.till > 0) {
            Brewer.give(p, new ItemStack(Items.EMERALD, t.till));
            p.displayClientMessage(Component.literal("You take " + t.till + " emerald(s) from the till.").withStyle(ChatFormatting.GREEN), true);
            t.till = 0;
            t.sync();
            w.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.5F);
            return InteractionResult.CONSUME;
        }
        if (p.isShiftKeyDown()) {
            for (int i = CUPS - 1; i >= 0; i--) {
                ItemStack s = t.cups.extractItem(i, 1, false);
                if (!s.isEmpty()) { t.touched = w.getGameTime(); Brewer.give(p, s); return InteractionResult.CONSUME; }
            }
        }
        p.displayClientMessage(Component.literal("Penguin Café: " + t.count() + "/8 cups. Coffee on it, sneak + empty hand to take one back. Villagers buy cups; the till: " + t.till + ".")
                .withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    /** brew.3: a thin wisp of steam now and then over a table with coffee on it (client only, nothing sent). */
    @Override public void animateTick(BlockState s, Level w, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (r.nextInt(3) != 0 || !(w.getBlockEntity(pos) instanceof Tile t)) return;
        int i = r.nextInt(CUPS);
        if (t.stacks.get(i).isEmpty()) return;
        double[][] at = {{0.25, 0.25}, {0.75, 0.25}, {0.25, 0.75}, {0.75, 0.75}, {0.5, 0.18}, {0.82, 0.5}, {0.5, 0.82}, {0.18, 0.5}};
        w.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + at[i][0], pos.getY() + 1.32, pos.getZ() + at[i][1], 0, 0.015, 0);
        // brew.6: a barista's Masterwork cup glints now and then
        if (Treat.quality(t.stacks.get(i)) >= 3 && r.nextInt(2) == 0)
            w.addParticle(ParticleTypes.END_ROD, pos.getX() + at[i][0] + (r.nextDouble() - 0.5) * 0.12, pos.getY() + 1.2, pos.getZ() + at[i][1] + (r.nextDouble() - 0.5) * 0.12, 0, 0.006, 0);
    }

    @Override protected void onRemove(BlockState s, Level w, BlockPos pos, BlockState n, boolean moved) {
        if (!s.is(n.getBlock()) && w.getBlockEntity(pos) instanceof Tile t) {
            for (ItemStack c : t.stacks) if (!c.isEmpty()) Block.popResource(w, pos, c);
            if (t.till > 0) Block.popResource(w, pos, new ItemStack(Items.EMERALD, t.till));
        }
        super.onRemove(s, w, pos, n, moved);
    }

    public static final class Tile extends BlockEntity {
        final NonNullList<ItemStack> stacks = NonNullList.withSize(CUPS, ItemStack.EMPTY);
        int till;
        UUID customer;
        int customerFor;
        /** brew.6, for the penguins' show (PenguinBarista): the cups last seen, and when a player or villager last
         *  touched them (their own sounds play then). Not saved. */
        int seen = -1;
        long touched;
        final ItemStack[] last = new ItemStack[CUPS];
        void snap() { for (int i = 0; i < CUPS; i++) last[i] = stacks.get(i).copy(); }

        /** The cups, for the barista and the penguins on break (coffee only in, one cup at a time). */
        public final IItemHandler cups = new IItemHandler() {
            @Override public int getSlots() { return CUPS; }
            @Override public ItemStack getStackInSlot(int i) { return stacks.get(i); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) {
                if (s.isEmpty() || !isItemValid(i, s)) return s;
                for (int k = 0; k < CUPS; k++) if (stacks.get(k).isEmpty()) {
                    if (!sim) { stacks.set(k, s.copyWithCount(1)); sync(); }
                    return s.copyWithCount(s.getCount() - 1);
                }
                return s;
            }
            @Override public ItemStack extractItem(int i, int n, boolean sim) {
                if (i < 0 || i >= CUPS || n <= 0 || stacks.get(i).isEmpty()) return ItemStack.EMPTY;
                ItemStack s = stacks.get(i).copy();
                if (!sim) { stacks.set(i, ItemStack.EMPTY); sync(); }
                return s;
            }
            @Override public int getSlotLimit(int i) { return 1; }
            @Override public boolean isItemValid(int i, ItemStack s) { return Treat.isCoffee(s); }
        };

        public Tile(BlockPos pos, BlockState s) { super(PenguinCafe.CAFE_TILE.get(), pos, s); }

        int count() { int n = 0; for (ItemStack s : stacks) if (!s.isEmpty()) n++; return n; }
        /** brew.3: for the table's renderer (the emeralds lie in the middle of the cloth). */
        public int till() { return till; }

        void sync() {
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        void tick(ServerLevel w, BlockPos pos) {
            long t = w.getGameTime() + pos.asLong();
            if (t % 10 == 0) PenguinBarista.atTable(w, pos, this);
            if (t % 40 == 0) for (Player p : w.players())   // brew.3: the level's few players, not an entity search
                if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 81 && !p.isSpectator())
                    p.addEffect(new MobEffectInstance(CafeEffects.COFFEE_HOUR, 100, 0, true, false, true));
            if (t % 20 != 0) return;
            if (customer != null) {
                customerFor += 20;
                if (!(w.getEntity(customer) instanceof Villager v) || !v.isAlive() || customerFor > 600 || count() == 0) { customer = null; return; }
                if (v.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < 6.5) {
                    for (int i = CUPS - 1; i >= 0; i--) if (!stacks.get(i).isEmpty()) { stacks.set(i, ItemStack.EMPTY); break; }
                    touched = w.getGameTime();
                    till = Math.min(64, till + 1);
                    sync();
                    w.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.9, v.getZ(), 5, 0.3, 0.2, 0.3, 0);
                    w.playSound(null, pos, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1F);
                    v.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
                    customer = null;
                } else if (customerFor % 60 == 0) walk(v, pos);
                return;
            }
            if (count() == 0 || till >= 64 || !w.isDay() || w.random.nextInt(20) != 0) return;
            Villager v = w.getNearestEntity(Villager.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(),
                    null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, new AABB(pos).inflate(16, 6, 16));
            if (v == null || v.isBaby() || v.isSleeping()) return;
            customer = v.getUUID();
            customerFor = 0;
            walk(v, pos);
        }

        /** A villager walks where its brain says: give it the table as its walk target. */
        static void walk(Villager v, BlockPos pos) {
            v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET,
                    new net.minecraft.world.entity.ai.memory.WalkTarget(pos, 0.6F, 1));
        }

        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.saveAdditional(t, r);
            ContainerHelper.saveAllItems(t, stacks, r);
            t.putInt("Till", till);
        }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.loadAdditional(t, r);
            for (int i = 0; i < CUPS; i++) stacks.set(i, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(t, stacks, r);
            till = t.getInt("Till");
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); saveAdditional(t, r); return t; }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
