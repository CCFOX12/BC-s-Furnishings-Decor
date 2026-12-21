package cc.fox.bcsfurnishings.fashion;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class FashionItem extends Item implements Trinket {
	private final FashionEntry entry;

	public FashionItem(FashionEntry entry, Item.Properties properties) {
		super(properties);
		this.entry = entry;
		TrinketsApi.registerTrinket(this, this);
	}

	public FashionEntry entry() {
		return this.entry;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return FashionSlots.equipToCosmetic(
				level,
				player,
				hand,
				this.entry.slot(),
				this.entry.fullSet(),
				true,
				this.entry,
				SoundEvents.ARMOR_EQUIP_GENERIC.value()
		);
	}

	@Override
	public boolean canEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
		if (!"cosmetic".equals(slot.inventory().getSlotType().getName())) {
			return false;
		}
		if (!this.entry.trinketGroup().equals(slot.inventory().getSlotType().getGroup())) {
			return false;
		}
		return FashionSlots.canWearWithCurrentSet(entity, this.entry);
	}

	@Override
	public void onEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
		if (entity.level().isClientSide() || !this.entry.fullSet()) {
			return;
		}
		if (entity instanceof Player player) {
			FashionSlots.ejectMixFashion(player);
		}
	}

	@Override
	public Holder<SoundEvent> getEquipSound(ItemStack stack, SlotReference slot, LivingEntity entity) {
		return SoundEvents.ARMOR_EQUIP_GENERIC;
	}
}
