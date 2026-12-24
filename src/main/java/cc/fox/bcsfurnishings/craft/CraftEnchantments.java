package cc.fox.bcsfurnishings.craft;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;

public final class CraftEnchantments {
	public static final ResourceKey<Enchantment> CARPENTRY = ResourceKey.create(
			Registries.ENCHANTMENT, BcsFurnishings.id("carpentry"));
	public static final ResourceKey<Enchantment> MASONRY = ResourceKey.create(
			Registries.ENCHANTMENT, BcsFurnishings.id("masonry"));
	public static final ResourceKey<Enchantment> SILK_BLADE = ResourceKey.create(
			Registries.ENCHANTMENT, BcsFurnishings.id("silk_blade"));
	public static final TagKey<Block> CARPENTER_EDITABLE = TagKey.create(
			Registries.BLOCK, BcsFurnishings.id("carpenter_editable"));
	public static final TagKey<Block> MASON_EDITABLE = TagKey.create(
			Registries.BLOCK, BcsFurnishings.id("mason_editable"));
	public static final TagKey<Block> SILK_BLADE_PLANTS = TagKey.create(
			Registries.BLOCK, BcsFurnishings.id("silk_blade_plants"));
	public static final TagKey<Item> MASON_CRAFT_MATERIALS = TagKey.create(
			Registries.ITEM, BcsFurnishings.id("mason_craft_materials"));
	public static final TagKey<Item> SILK_BLADE_CRAFT_MATERIALS = TagKey.create(
			Registries.ITEM, BcsFurnishings.id("silk_blade_craft_materials"));
	public static RecipeSerializer<UniqueRingBookRecipe> UNIQUE_RING_BOOK;

	private CraftEnchantments() {
	}

	public static void register() {
		CraftFreeze.register();
		UNIQUE_RING_BOOK = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("unique_ring_book"),
				new UniqueRingBookRecipe.Serializer()
		);
		CraftInteractions.register();
		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> {
			HolderLookup.Provider holders = entries.getContext().holders();
			entries.accept(book(holders, CARPENTRY));
			entries.accept(book(holders, MASONRY));
			entries.accept(book(holders, SILK_BLADE));
		});
	}

	public static ItemStack book(HolderLookup.Provider registries, ResourceKey<Enchantment> enchantment) {
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		Holder<Enchantment> holder = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
		ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		stored.set(holder, 1);
		book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
		return book;
	}

	public static boolean isOurs(Enchantment enchantment, HolderLookup.Provider registries) {
		HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
		return same(lookup, CARPENTRY, enchantment)
				|| same(lookup, MASONRY, enchantment)
				|| same(lookup, SILK_BLADE, enchantment);
	}

	public static boolean onlyOurs(ItemStack stack) {
		ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
		if (enchantments.isEmpty()) {
			return false;
		}
		for (Holder<Enchantment> holder : enchantments.keySet()) {
			if (!holder.is(CARPENTRY) && !holder.is(MASONRY) && !holder.is(SILK_BLADE)) {
				return false;
			}
		}
		return true;
	}

	private static boolean same(
			HolderLookup.RegistryLookup<Enchantment> lookup,
			ResourceKey<Enchantment> key,
			Enchantment enchantment
	) {
		return lookup.get(key).map(holder -> holder.value() == enchantment).orElse(false);
	}
}
