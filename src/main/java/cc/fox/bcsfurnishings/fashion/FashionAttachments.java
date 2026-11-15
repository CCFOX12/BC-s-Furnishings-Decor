package cc.fox.bcsfurnishings.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.LivingEntity;

public final class FashionAttachments {
	public static final AttachmentType<Boolean> HIDE_ARMOR = AttachmentRegistry.create(
			BcsFurnishings.id("hide_armor"),
			builder -> builder
					.persistent(Codec.BOOL)
					.copyOnDeath()
					.initializer(() -> Boolean.FALSE)
					.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
	);

	private FashionAttachments() {
	}

	public static void register() {
		// static field registration
	}

	public static boolean hideArmor(LivingEntity entity) {
		return Boolean.TRUE.equals(entity.getAttachedOrElse(HIDE_ARMOR, Boolean.FALSE));
	}
}
