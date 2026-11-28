package ram.talia.hexal.common.recipe;

import at.petrak.hexcasting.common.lib.HexStateIngredients;
import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import at.petrak.hexcasting.common.recipe.ingredient.state.StateIngredient;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import ram.talia.hexal.api.HexalAPI;

import java.util.function.Supplier;

public record FreezeRecipe(StateIngredient blockIn, BlockState result) implements Recipe<RecipeInput> {
    private static final MapCodec<FreezeRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        HexStateIngredients.TYPED_CODEC.fieldOf("blockIn").forGetter(FreezeRecipe::blockIn),
        BlockState.CODEC.fieldOf("result").forGetter(FreezeRecipe::result)
    ).apply(instance, FreezeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, FreezeRecipe> STREAM_CODEC = StreamCodec.composite(
        HexStateIngredients.TYPED_STREAM_CODEC, FreezeRecipe::blockIn,
        ByteBufCodecs.VAR_INT.map(Block::stateById, Block::getId), FreezeRecipe::result,
        FreezeRecipe::new
    );

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, HexalAPI.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, HexalAPI.MOD_ID);
    public static final Supplier<RecipeType<FreezeRecipe>> TYPE = TYPES.register("freeze",
        () -> RecipeType.simple(HexalAPI.modLoc("freeze")));
    private static final Supplier<RecipeSerializer<FreezeRecipe>> SERIALIZER = SERIALIZERS.register("freeze",
        () -> new RecipeSerializer<>(CODEC, STREAM_CODEC));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
    }

    public boolean matches(BlockState state) { return blockIn.test(state); }
    public BlockState apply(BlockState state) { return BrainsweepRecipe.copyProperties(state, result); }
    @Override public boolean matches(RecipeInput input, Level world) { return false; }
    @Override public ItemStack assemble(RecipeInput input) { return ItemStack.EMPTY; }
    @Override public RecipeSerializer<FreezeRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public RecipeType<FreezeRecipe> getType() { return TYPE.get(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }
}
