package dev.penguincafe;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * CD3: the Moka Pot and the Cezve. Set one on a heat source (Farmer's Delight's Stove, a lit campfire, magma...), pour in
 * water (bucket or bottle), add the beans (Moka Pot: dark roast; Cezve: medium roast) and it brews on its own: the moka
 * gurgles out three espressos, the copper cezve foams up two Turkish coffees. Pour them out with glass bottles; the spent
 * grounds pop out after the last one (CD8).
 */
public final class Brewer extends BaseEntityBlock {
    public enum Kind { MOKA, CEZVE }

    public static final BooleanProperty BREWING = BooleanProperty.create("brewing");
    public static final IntegerProperty CUPS = IntegerProperty.create("cups", 0, 3);
    static final int BREW_TICKS = 240;
    static final TagKey<Block> HEAT = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.parse("farmersdelight:heat_sources"));

    final Kind kind;
    private static final VoxelShape MOKA = Block.box(5, 0, 5, 11, 10, 11), CEZVE = Block.box(4.5, 0, 4.5, 11.5, 6, 11.5);

    Brewer(Kind kind, Properties p) {
        super(p);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(BREWING, false).setValue(CUPS, 0));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new Brewer(kind, p)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HorizontalDirectionalBlock.FACING, BREWING, CUPS); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos pos, CollisionContext c) { return kind == Kind.MOKA ? MOKA : CEZVE; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState s) { return new Tile(pos, s); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level w, BlockState s, BlockEntityType<T> t) {
        return w.isClientSide || t != PenguinCafe.BREWER_TILE.get() ? null : (lv, pos, st, be) -> ((Tile) be).tick((ServerLevel) lv, pos, st);
    }

    Supplier<net.minecraft.world.item.Item> beans() { return kind == Kind.MOKA ? PenguinCafe.DARK_ROAST : PenguinCafe.MEDIUM_ROAST; }
    Supplier<net.minecraft.world.item.Item> drink() { return kind == Kind.MOKA ? PenguinCafe.MOKA_ESPRESSO : PenguinCafe.TURKISH_COFFEE; }
    int batch() { return kind == Kind.MOKA ? 3 : 2; }
    String title() { return kind == Kind.MOKA ? "Moka Pot" : "Cezve"; }

    static boolean heated(Level w, BlockPos pos) {
        BlockState below = w.getBlockState(pos.below());
        if (below.is(HEAT)) return true;
        if (below.getBlock() instanceof CampfireBlock) return below.getValue(CampfireBlock.LIT);
        return below.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || below.is(net.minecraft.world.level.block.Blocks.LAVA_CAULDRON);
    }

    static boolean water(ItemStack s) {
        if (s.is(Items.WATER_BUCKET)) return true;
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        return s.is(Items.POTION) && pc != null && pc.is(Potions.WATER);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState st, Level w, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!(w.getBlockEntity(pos) instanceof Tile t)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (w.isClientSide) return ItemInteractionResult.SUCCESS;
        if (t.cups > 0 && held.is(Items.GLASS_BOTTLE)) {
            held.consume(1, p);
            give(p, new ItemStack(drink().get()));
            t.cups--;
            w.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
            PenguinBarista.poured((ServerLevel) w, pos, p);   // brew.6: a penguin beside the pot cheers the pour
            if (t.cups == 0) Block.popResource(w, pos.above(), new ItemStack(PenguinCafe.SPENT_GROUNDS.get()));
            t.changed();
            return ItemInteractionResult.CONSUME;
        }
        if (t.cups > 0) { p.displayClientMessage(Component.literal("Pour it out with a glass bottle first (" + t.cups + " left).").withStyle(ChatFormatting.YELLOW), true); return ItemInteractionResult.CONSUME; }
        if (!t.water && water(held)) {
            p.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, p, new ItemStack(held.is(Items.WATER_BUCKET) ? Items.BUCKET : Items.GLASS_BOTTLE)));
            t.water = true;
            w.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.3F);
            t.changed();
            return ItemInteractionResult.CONSUME;
        }
        if (!t.loaded && held.is(beans().get())) {
            held.consume(1, p);
            t.loaded = true;
            w.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6F, 1.6F);
            t.changed();
            return ItemInteractionResult.CONSUME;
        }
        if (held.getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() == this) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        status(p, t, w, pos);
        return ItemInteractionResult.CONSUME;
    }

    @Override protected InteractionResult useWithoutItem(BlockState st, Level w, BlockPos pos, Player p, BlockHitResult hit) {
        if (!w.isClientSide && w.getBlockEntity(pos) instanceof Tile t) status(p, t, w, pos);
        return InteractionResult.sidedSuccess(w.isClientSide);
    }

    private void status(Player p, Tile t, Level w, BlockPos pos) {
        String beans = kind == Kind.MOKA ? "Dark Roast beans" : "Medium Roast beans";
        String msg;
        if (t.cups > 0) msg = t.cups + " cup(s) ready: use a glass bottle.";
        else if (!t.water) msg = "Pour in water (a bucket or a water bottle).";
        else if (!t.loaded) msg = "Add " + beans + ".";
        else if (!heated(w, pos)) msg = "Set it on heat: a Stove, a lit campfire or magma.";
        else msg = "Brewing... " + (100 * t.progress / BREW_TICKS) + "%";
        p.displayClientMessage(Component.literal(title() + ": " + msg).withStyle(ChatFormatting.GOLD), true);
    }

    static void give(Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    /** brew.3: brewing, steam from the moka's spout (or the cezve's foam) and a gurgle; ready, a lazy wisp says "pour me". */
    @Override public void animateTick(BlockState s, Level w, BlockPos pos, RandomSource r) {
        boolean brewing = s.getValue(BREWING);
        if (!brewing && s.getValue(CUPS) == 0) return;
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5, y = pos.getY() + (kind == Kind.MOKA ? 0.6 : 0.38);
        if (kind == Kind.MOKA) {   // the spout points to the block's front
            var f = s.getValue(HorizontalDirectionalBlock.FACING);
            x += f.getStepX() * 0.22; z += f.getStepZ() * 0.22;
        }
        if (!brewing) {
            if (r.nextInt(4) == 0) w.addParticle(ParticleTypes.WHITE_SMOKE, x, y + 0.05, z, 0, 0.012, 0);
            return;
        }
        w.addParticle(ParticleTypes.WHITE_SMOKE, x + (r.nextDouble() - 0.5) * 0.1, y, z + (r.nextDouble() - 0.5) * 0.1, 0, 0.035, 0);
        if (kind == Kind.CEZVE && r.nextInt(3) == 0)
            w.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.35 + r.nextDouble() * 0.3, y - 0.02, pos.getZ() + 0.35 + r.nextDouble() * 0.3, 0, 0.01, 0);
        if (r.nextInt(10) == 0) w.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4F, 1.4F + r.nextFloat() * 0.3F, false);
    }

    @Override protected void onRemove(BlockState s, Level w, BlockPos pos, BlockState n, boolean moved) {
        if (!s.is(n.getBlock()) && w.getBlockEntity(pos) instanceof Tile t && t.loaded) Block.popResource(w, pos, new ItemStack(beans().get()));
        super.onRemove(s, w, pos, n, moved);
    }

    public static final class Tile extends BlockEntity {
        boolean water, loaded;
        int progress, cups;

        public Tile(BlockPos pos, BlockState s) { super(PenguinCafe.BREWER_TILE.get(), pos, s); }

        Brewer block() { return (Brewer) getBlockState().getBlock(); }

        void tick(ServerLevel w, BlockPos pos, BlockState st) {
            if ((w.getGameTime() + pos.asLong()) % 10 == 0) PenguinBarista.atPot(w, pos, this);   // brew.6: the barista at work
            // brew.3: an idle pot (not filled, or waiting to be poured) with its state already right does nothing
            if (!(water && loaded && cups == 0) && progress == 0 && !st.getValue(BREWING) && st.getValue(CUPS) == Math.min(3, cups)) return;
            boolean brewing = cups == 0 && water && loaded && heated(w, pos);
            if (brewing) {
                if (++progress >= BREW_TICKS) {
                    progress = 0;
                    water = loaded = false;
                    cups = block().batch();
                    w.playSound(null, pos, block().kind == Kind.MOKA ? SoundEvents.BREWING_STAND_BREW : SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.9F, 1.2F);
                    w.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.02);
                    brewing = false;
                    setChanged();
                    PenguinBarista.brewed(w, pos);
                }
            } else if (progress > 0 && !(water && loaded)) progress = 0;
            BlockState want = st.setValue(BREWING, brewing).setValue(CUPS, Math.min(3, cups));
            if (want != st) w.setBlock(pos, want, Block.UPDATE_CLIENTS);
        }

        void changed() {
            setChanged();
            if (level != null) {
                BlockState st = getBlockState();
                BlockState want = st.setValue(CUPS, Math.min(3, cups));
                if (want != st) level.setBlock(worldPosition, want, Block.UPDATE_CLIENTS);
            }
        }

        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.saveAdditional(t, r);
            t.putBoolean("Water", water); t.putBoolean("Beans", loaded); t.putInt("Progress", progress); t.putInt("Cups", cups);
        }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.loadAdditional(t, r);
            water = t.getBoolean("Water"); loaded = t.getBoolean("Beans"); progress = t.getInt("Progress"); cups = t.getInt("Cups");
        }
    }
}
