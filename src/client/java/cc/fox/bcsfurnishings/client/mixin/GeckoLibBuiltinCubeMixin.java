package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.geckolib.ShaderSafeCubes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import software.bernie.geckolib.loading.json.raw.Cube;
import software.bernie.geckolib.loading.object.BakedModelFactory;

/**
 * Thickens 0-axis geo cubes at bake so opposite faces are not coincident.
 * See {@link cc.fox.bcsfurnishings.client.geckolib.ShaderSafeCubes}.
 */
@Mixin(value = BakedModelFactory.Builtin.class, remap = false)
public class GeckoLibBuiltinCubeMixin {
	@ModifyVariable(method = "constructCube", at = @At("HEAD"), argsOnly = true)
	private Cube bcsfurnishings$thickenFlatCubes(Cube cube) {
		return ShaderSafeCubes.thickenFlat(cube);
	}
}
