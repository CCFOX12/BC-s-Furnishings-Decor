package cc.fox.bcsfurnishings.craft;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

public class UniqueRingBookRecipe extends CustomRecipe {
	private final TagKey<Item> ingredientTag;
	private final ResourceKey<Enchantment> enchantment;

	public UniqueRingBookRecipe(CraftingBookCategory category, TagKey<Item> ingredientTag, ResourceKey<Enchantment> enchantment) {
		super(category);
		this.ingredientTag = ingredientTag;
		this.enchantment = enchantment;
	}

	public TagKey<Item> ingredientTag() {
		return this.ingredientTag;
	}

	public ResourceKey<Enchantment> enchantment() {
		return this.enchantment;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return inspect(input);
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
		if (!inspect(input)) {
			return ItemStack.EMPTY;
		}
		return CraftEnchantments.book(registries, this.enchantment);
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return CraftEnchantments.UNIQUE_RING_BOOK;
	}

	@Override
	public List<RecipeDisplay> display() {
		SlotDisplay ring = new SlotDisplay.TagSlotDisplay(this.ingredientTag);
		SlotDisplay star = new SlotDisplay.ItemSlotDisplay(Items.NETHER_STAR);
		List<SlotDisplay> slots = new ArrayList<>(9);
		for (int i = 0; i < 9; i++) {
			slots.add(i == 4 ? star : ring);
		}
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		book.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		Identifier id = this.enchantment.identifier();
		book.set(DataComponents.ITEM_NAME, Component.translatable(
				"item.bcs_furnishings.enchanted_book_preview",
				Component.translatable("enchantment." + id.getNamespace() + "." + id.getPath())
		));
		return List.of(new ShapedCraftingRecipeDisplay(
				3,
				3,
				slots,
				new SlotDisplay.ItemStackSlotDisplay(book),
				new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
		));
	}

	private boolean inspect(CraftingInput input) {
		if (input.width() != 3 || input.height() != 3) {
			return false;
		}
		if (!input.getItem(1, 1).is(Items.NETHER_STAR)) {
			return false;
		}
		Set<Item> seen = new HashSet<>();
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				if (x == 1 && y == 1) {
					continue;
				}
				ItemStack stack = input.getItem(x, y);
				if (stack.isEmpty() || !stack.is(this.ingredientTag) || !seen.add(stack.getItem())) {
					return false;
				}
			}
		}
		return seen.size() == 8;
	}

	public static class Serializer implements RecipeSerializer<UniqueRingBookRecipe> {
		public static final MapCodec<UniqueRingBookRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC)
						.forGetter(UniqueRingBookRecipe::category),
				TagKey.hashedCodec(Registries.ITEM).fieldOf("ingredient_tag")
						.forGetter(UniqueRingBookRecipe::ingredientTag),
				ResourceKey.codec(Registries.ENCHANTMENT).fieldOf("enchantment")
						.forGetter(UniqueRingBookRecipe::enchantment)
		).apply(instance, UniqueRingBookRecipe::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, UniqueRingBookRecipe> STREAM_CODEC = StreamCodec.composite(
				CraftingBookCategory.STREAM_CODEC,
				UniqueRingBookRecipe::category,
				TagKey.streamCodec(Registries.ITEM),
				UniqueRingBookRecipe::ingredientTag,
				ResourceKey.streamCodec(Registries.ENCHANTMENT),
				UniqueRingBookRecipe::enchantment,
				UniqueRingBookRecipe::new
		);

		@Override
		public MapCodec<UniqueRingBookRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, UniqueRingBookRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
