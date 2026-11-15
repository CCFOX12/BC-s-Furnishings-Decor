package cc.fox.bcsfurnishings.mixin;

import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Server-side skin fill writes a resolved profile onto vanilla player heads.
 */
@Mixin(SkullBlockEntity.class)
public interface SkullBlockEntityAccessor {
	@Accessor("owner")
	void setOwner(ResolvableProfile owner);
}
