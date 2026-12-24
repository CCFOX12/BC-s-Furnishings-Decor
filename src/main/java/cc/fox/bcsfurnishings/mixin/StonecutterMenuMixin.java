package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import cc.fox.bcsfurnishings.statue.PlayerStatueStonecuttingRecipe;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After vanilla fills the stonecutter output, stamp a signed profile from the
 * in-memory skin store onto player heads and statues. Name-only recipes stay
 * on disk; this path is memory-only (no session / CDN I/O).
 * <p>
 * Also re-filters statue options after vanilla {@code selectByInput}
 * (ingredient-only). Server lists carry {@link RecipeHolder}s so {@code matches}
 * applies. The client list comes from {@code ClientboundUpdateRecipesPacket}
 * via {@code SelectableRecipe.noRecipeCodec()}, so {@code recipe()} is empty and
 * the button icon is {@code optionDisplay()} (JSON result, no {@code PROFILE}).
 */
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
	@Shadow
	@Final
	private ContainerLevelAccess access;

	@Shadow
	@Final
	private Level level;

	@Shadow
	@Final
	private DataSlot selectedRecipeIndex;

	@Shadow
	@Final
	ResultContainer resultContainer;

	@Shadow
	private SelectableRecipe.SingleInputSet<StonecutterRecipe> recipesForInput;

	@Inject(
			method = "setupRecipeList(Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("TAIL")
	)
	private void bcsfurnishings$filterStatueRecipes(ItemStack stack, CallbackInfo ci) {
		this.bcsfurnishings$dropUnmatchedStatueRecipes(stack);
	}

	@Inject(
			method = "setupResultSlot(I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/StonecutterMenu;broadcastChanges()V")
	)
	private void bcsfurnishings$fillSignedProfile(int selectedRecipe, CallbackInfo ci) {
		this.access.execute((level, pos) -> {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			ItemStack result = this.resultContainer.getItem(0);
			if (result.isEmpty() || (!result.is(Items.PLAYER_HEAD) && !PlayerStatueBlocks.isStatue(result))) {
				return;
			}
			ResolvableProfile profile = result.get(DataComponents.PROFILE);
			if (profile == null || PlayerProfiles.hasTextures(profile.partialProfile())) {
				return;
			}
			GameProfile resolved = PlayerProfiles.resolveFromMemory(serverLevel.getServer(), profile);
			if (resolved == null || !PlayerProfiles.hasTextures(resolved)) {
				return;
			}
			ItemStack updated = result.copy();
			updated.set(DataComponents.PROFILE, ResolvableProfile.createResolved(resolved));
			this.resultContainer.setItem(0, updated);
		});
	}

	@Unique
	private void bcsfurnishings$dropUnmatchedStatueRecipes(ItemStack stack) {
		if (stack.isEmpty() || this.recipesForInput.isEmpty()) {
			return;
		}
		SingleRecipeInput input = new SingleRecipeInput(stack);
		List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> kept = new ArrayList<>();
		boolean dropped = false;
		for (SelectableRecipe.SingleInputEntry<StonecutterRecipe> entry : this.recipesForInput.entries()) {
			if (!this.bcsfurnishings$keepStatueOption(entry, input, stack)) {
				dropped = true;
				continue;
			}
			kept.add(entry);
		}
		if (!dropped) {
			return;
		}
		this.recipesForInput = new SelectableRecipe.SingleInputSet<>(List.copyOf(kept));
		if (this.selectedRecipeIndex.get() >= this.recipesForInput.size()) {
			this.selectedRecipeIndex.set(-1);
		}
	}

	@Unique
	private boolean bcsfurnishings$keepStatueOption(
			SelectableRecipe.SingleInputEntry<StonecutterRecipe> entry,
			SingleRecipeInput input,
			ItemStack stack
	) {
		RecipeHolder<StonecutterRecipe> holder = entry.recipe().recipe().orElse(null);
		if (holder != null) {
			if (holder.value() instanceof PlayerStatueStonecuttingRecipe statueRecipe) {
				return statueRecipe.matches(input, this.level);
			}
			return true;
		}
		if (PlayerStatueStonecuttingRecipe.acceptsInput(stack)) {
			return true;
		}
		SlotDisplay display = entry.recipe().optionDisplay();
		return !(display instanceof SlotDisplay.ItemStackSlotDisplay stackDisplay)
				|| !PlayerStatueBlocks.isStatue(stackDisplay.stack());
	}
}
