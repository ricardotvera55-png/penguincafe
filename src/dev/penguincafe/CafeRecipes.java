package dev.penguincafe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The café's own recipe kinds: the Barista penguin's menu, and a scroll written over in Espresso Ink. */
public final class CafeRecipes {
    private CafeRecipes() { }

    static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, PenguinCafe.ID);
    static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, PenguinCafe.ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<Barista>> BARISTA_TYPE = TYPES.register("barista",
            () -> RecipeType.simple(PenguinCafe.id("barista")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<Barista>> BARISTA = SERIALIZERS.register("barista", () -> Barista.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<InkedScroll>> INKED_SCROLL =
            SERIALIZERS.register("inked_scroll", () -> new SimpleCraftingRecipeSerializer<>(InkedScroll::new));

    /**
     * CP1/CX1: what a Barista penguin brews, and where. Penguin Pals reads these by their recipe type id: the ingredients
     * (one item each), the result, and the station in the group field: "moka" (a Moka Pot on heat), "cezve" (a Cezve on
     * heat), "cauldron" (Iron's Alchemist Cauldron or the Arcane Cooking Pot) or "counter" (a Penguin Café table). Never
     * matched by any crafting block: only the penguins use them.
     */
    public record Barista(String station, NonNullList<Ingredient> parts, ItemStack result) implements Recipe<RecipeInput> {
        static final MapCodec<Barista> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("station").forGetter(Barista::station),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").xmap(l -> {
                    NonNullList<Ingredient> n = NonNullList.create(); n.addAll(l); return n; }, l -> l).forGetter(Barista::parts),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(Barista::result)).apply(i, Barista::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Barista> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Barista::station,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).map(l -> { NonNullList<Ingredient> n = NonNullList.create(); n.addAll(l); return n; }, l -> l), Barista::parts,
                ItemStack.STREAM_CODEC, Barista::result, Barista::new);
        static final RecipeSerializer<Barista> SERIALIZER = new RecipeSerializer<>() {
            @Override public MapCodec<Barista> codec() { return CODEC; }
            @Override public StreamCodec<RegistryFriendlyByteBuf, Barista> streamCodec() { return STREAM; }
        };

        @Override public boolean matches(RecipeInput in, Level w) { return false; }
        @Override public ItemStack assemble(RecipeInput in, HolderLookup.Provider r) { return result.copy(); }
        @Override public boolean canCraftInDimensions(int a, int b) { return false; }
        @Override public ItemStack getResultItem(HolderLookup.Provider r) { return result; }
        @Override public NonNullList<Ingredient> getIngredients() { return parts; }
        @Override public String getGroup() { return station; }
        @Override public boolean isSpecial() { return true; }
        @Override public RecipeSerializer<?> getSerializer() { return BARISTA.get(); }
        @Override public RecipeType<?> getType() { return BARISTA_TYPE.get(); }
    }

    static final String INK = "penguincafe_espresso_ink";
    static final ResourceLocation SCROLL = ResourceLocation.parse("irons_spellbooks:scroll");

    static boolean inked(ItemStack s) {
        var t = Treat.data(s);   // brew.3: no copy (checked for both hands every few ticks)
        return t != null && t.getBoolean(INK);
    }

    /** CM3: an Iron's scroll and Espresso Ink in the crafting grid: the same scroll, which now casts faster. */
    public static final class InkedScroll extends CustomRecipe {
        public InkedScroll(CraftingBookCategory c) { super(c); }

        private static boolean scroll(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).equals(SCROLL); }

        @Override public boolean matches(CraftingInput in, Level w) {
            int scrolls = 0, inks = 0;
            for (int i = 0; i < in.size(); i++) {
                ItemStack s = in.getItem(i);
                if (s.isEmpty()) continue;
                if (scroll(s) && !inked(s)) scrolls++;
                else if (s.is(PenguinCafe.ESPRESSO_INK.get())) inks++;
                else return false;
            }
            return scrolls == 1 && inks == 1;
        }

        @Override public ItemStack assemble(CraftingInput in, HolderLookup.Provider r) {
            for (int i = 0; i < in.size(); i++) {
                ItemStack s = in.getItem(i);
                if (scroll(s)) {
                    ItemStack out = s.copyWithCount(1);
                    CompoundTag t = out.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    t.putBoolean(INK, true);
                    out.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                    return out;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override public boolean canCraftInDimensions(int a, int b) { return a * b >= 2; }
        @Override public RecipeSerializer<?> getSerializer() { return INKED_SCROLL.get(); }
    }
}
