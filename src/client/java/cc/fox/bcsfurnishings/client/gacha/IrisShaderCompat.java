package cc.fox.bcsfurnishings.client.gacha;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Runtime only Iris probe.
 * * No compile dependency.
 * * Bind once; {@link #isShaderPackInUse()} is a {@link MethodHandle} call.
 */
public final class IrisShaderCompat {
	private static final MethodHandle IS_SHADER_PACK_IN_USE;

	static {
		MethodHandle handle = null;
		try {
			if (FabricLoader.getInstance().isModLoaded("iris")) {
				Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
				MethodHandles.Lookup lookup = MethodHandles.publicLookup();
				Object instance = lookup
						.findStatic(apiClass, "getInstance", MethodType.methodType(apiClass))
						.invoke();
				handle = lookup
						.findVirtual(apiClass, "isShaderPackInUse", MethodType.methodType(boolean.class))
						.bindTo(instance)
						.asType(MethodType.methodType(boolean.class));
			}
		} catch (Throwable ignored) {
			handle = null;
		}
		IS_SHADER_PACK_IN_USE = handle;
	}

	private IrisShaderCompat() {
	}

	public static boolean isShaderPackInUse() {
		MethodHandle handle = IS_SHADER_PACK_IN_USE;
		if (handle == null) {
			return false;
		}
		try {
			return (boolean) handle.invokeExact();
		} catch (Throwable ignored) {
			return false;
		}
	}
}
