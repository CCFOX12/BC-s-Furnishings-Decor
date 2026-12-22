package cc.fox.bcsfurnishings.trim;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import org.jspecify.annotations.Nullable;

public class TrimRemovalRecipe implements SmithingRecipe {
	final Ingredient template;
	final Ingredient base;
	final Ingredient addition;
	@Nullable
	private PlacementInfo placementInfo;

	public TrimRemovalRecipe(Ingredient template, Ingredient base, Ingredient addition) {
		this.template = template;
		this.base = base;
		this.addition = addition;
	}

	@Override
	public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
		return StackedTrims.removeTop(input.base());
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.of(this.template);
	}

	@Override
	public Ingredient baseIngredient() {
		return this.base;
	}

	@Override
	public Optional<Ingredient> additionIngredient() {
		return Optional.of(this.addition);
	}

	@Override
	public RecipeSerializer<TrimRemovalRecipe> getSerializer() {
		return ArmorTrimItems.TRIM_REMOVAL_SERIALIZER;
	}

	@Override
	public PlacementInfo placementInfo() {
		if (this.placementInfo == null) {
			this.placementInfo = PlacementInfo.create(List.of(this.template, this.base, this.addition));
		}
		return this.placementInfo;
	}

	@Override
	@SuppressWarnings("deprecation")
	public List<RecipeDisplay> display() {
		return List.of(new SmithingRecipeDisplay(
				this.template.display(),
				this.base.display(),
				this.addition.display(),
				this.base.display(),
				new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)
		));
	}

	public static class Serializer implements RecipeSerializer<TrimRemovalRecipe> {
		public static final MapCodec<TrimRemovalRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Ingredient.CODEC.fieldOf("template").forGetter(recipe -> recipe.template),
				Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
				Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition)
		).apply(instance, TrimRemovalRecipe::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, TrimRemovalRecipe> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC,
				recipe -> recipe.template,
				Ingredient.CONTENTS_STREAM_CODEC,
				recipe -> recipe.base,
				Ingredient.CONTENTS_STREAM_CODEC,
				recipe -> recipe.addition,
				TrimRemovalRecipe::new
		);

		@Override
		public MapCodec<TrimRemovalRecipe> codec() {
			return CODEC;
		}

		@Override
		@SuppressWarnings("deprecation")
		public StreamCodec<RegistryFriendlyByteBuf, TrimRemovalRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
