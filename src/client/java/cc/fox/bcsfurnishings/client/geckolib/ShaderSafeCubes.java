package cc.fox.bcsfurnishings.client.geckolib;

import software.bernie.geckolib.loading.json.raw.Cube;

/**
 * Vanilla-style 0-thickness planes (gills, tails, wings) bake into coincident
 * quads. GeckoLib then flips their back-face normals, so Iris/Photon light both
 * sides as one and the overlapping faces read as black. Give those axes a
 * fraction of a pixel so each cube is a real slab.
 */
public final class ShaderSafeCubes {
	static final double MIN_AXIS = 0.1;

	private ShaderSafeCubes() {
	}

	public static Cube thickenFlat(Cube cube) {
		double[] size = cube.size();
		double[] origin = cube.origin();
		if (size == null || origin == null || size.length < 3 || origin.length < 3) {
			return cube;
		}
		boolean flat = false;
		for (int i = 0; i < 3; i++) {
			if (Math.abs(size[i]) < MIN_AXIS) {
				flat = true;
				break;
			}
		}
		if (!flat) {
			return cube;
		}
		double[] newSize = size.clone();
		double[] newOrigin = origin.clone();
		for (int i = 0; i < 3; i++) {
			if (Math.abs(newSize[i]) < MIN_AXIS) {
				newOrigin[i] -= (MIN_AXIS - newSize[i]) * 0.5;
				newSize[i] = MIN_AXIS;
			}
		}
		return new Cube(cube.inflate(), cube.mirror(), newOrigin, cube.pivot(), cube.rotation(), newSize, cube.uv());
	}
}
