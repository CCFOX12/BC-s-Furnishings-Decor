package cc.fox.bcsfurnishings.client.mixin;

import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Replaces GeckoLib's inverted-flat-cube normal flip. That flip makes both
 * faces of a 0-thickness plane share a normal, which Iris/Photon then light
 * as black. See {@link cc.fox.bcsfurnishings.client.geckolib.ShaderSafeCubes}.
 * Applies to every GeoCube in the process, not only this mod.
 */
@Mixin(value = RenderUtil.class, remap = false)
public class GeckoLibCubeNormalMixin {
	@Inject(method = "fixInvertedFlatCube", at = @At("HEAD"), cancellable = true)
	private static void bcsfurnishings$keepOppositeFaceNormals(GeoCube cube, Vector3f normal, CallbackInfo ci) {
		if (normal.lengthSquared() > 1.0e-8f) {
			normal.normalize();
		} else {
			normal.set(0f, 1f, 0f);
		}
		ci.cancel();
	}
}
