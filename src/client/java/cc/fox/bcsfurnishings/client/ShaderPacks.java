package cc.fox.bcsfurnishings.client;

import java.lang.reflect.Method;

/**
 * Iris is runtime-only. Reflect once so compile does not depend on it, and so
 * unread notice glow / outline routing does not {@code Class.forName} every frame.
 */
public final class ShaderPacks {
	private static final Object API;
	private static final Method IN_USE;
	private static final Method SHADOW_PASS;

	static {
		Object api = null;
		Method inUse = null;
		Method shadowPass = null;
		try {
			Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			api = type.getMethod("getInstance").invoke(null);
			inUse = type.getMethod("isShaderPackInUse");
			shadowPass = type.getMethod("isRenderingShadowPass");
		} catch (Throwable ignored) {
		}
		API = api;
		IN_USE = inUse;
		SHADOW_PASS = shadowPass;
	}

	private ShaderPacks() {
	}

	public static boolean inUse() {
		return invoke(IN_USE);
	}

	public static boolean shadowPass() {
		return invoke(SHADOW_PASS);
	}

	private static boolean invoke(Method method) {
		if (API == null || method == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(method.invoke(API));
		} catch (Throwable ignored) {
			return false;
		}
	}
}
