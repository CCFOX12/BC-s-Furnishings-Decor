package cc.fox.bcsfurnishings.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

public record FashionEntry(
		String id,
		FashionKind kind,
		EquipmentSlot slot,
		boolean fullSet,
		String wideTexture,
		@Nullable String slimTexture,
		FashionRegion region,
		int bootRows
) {
	public FashionEntry {
		bootRows = Math.clamp(bootRows, 1, 11);
	}

	public Identifier identifier() {
		return BcsFurnishings.id(this.id);
	}

	public Identifier texturePath(boolean slim) {
		String rel = (slim && this.slimTexture != null && !this.slimTexture.isEmpty())
				? this.slimTexture
				: this.wideTexture;
		return BcsFurnishings.id("textures/fashion/" + rel + ".png");
	}

	public String trinketGroup() {
		return this.slot.getName();
	}
}
