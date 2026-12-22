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
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public class TrimGlowRecipe implements SmithingRecipe {
	final Ingredient base;
	final Ingredient addition;
	@Nullable
	private PlacementInfo placementInfo;

	public TrimGlowRecipe(Ingredient base, Ingredient addition) {
		this.base = base;
		this.addition = addition;
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.empty();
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
	public boolean matches(SmithingRecipeInput input, Level level) {
		return input.template().isEmpty()
				&& this.base.test(input.base())
				&& this.addition.test(input.addition())
				&& StackedTrims.canApplyGlow(input.base(), input.addition());
	}

	@Override
	public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
		return StackedTrims.applyGlow(input.base(), input.addition());
	}

	@Override
	public RecipeSerializer<TrimGlowRecipe> getSerializer() {
		return ArmorTrimItems.TRIM_GLOW_SERIALIZER;
	}

	@Override
	public PlacementInfo placementInfo() {
		if (this.placementInfo == null) {
			this.placementInfo = PlacementInfo.create(List.of(this.base, this.addition));
		}
		return this.placementInfo;
	}

	@Override
	@SuppressWarnings("deprecation")
	public List<RecipeDisplay> display() {
		return List.of(new SmithingRecipeDisplay(
				SlotDisplay.Empty.INSTANCE,
				this.base.display(),
				this.addition.display(),
				this.base.display(),
				new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)
		));
	}

	public static class Serializer implements RecipeSerializer<TrimGlowRecipe> {
		public static final MapCodec<TrimGlowRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
				Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition)
		).apply(instance, TrimGlowRecipe::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, TrimGlowRecipe> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC,
				recipe -> recipe.base,
				Ingredient.CONTENTS_STREAM_CODEC,
				recipe -> recipe.addition,
				TrimGlowRecipe::new
		);

		@Override
		public MapCodec<TrimGlowRecipe> codec() {
			return CODEC;
		}

		@Override
		@SuppressWarnings("deprecation")
		public StreamCodec<RegistryFriendlyByteBuf, TrimGlowRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
