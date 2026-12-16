package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.dance.style.DanceStyles;
import cc.fox.bcsfurnishings.dance.DanceSyncS2CPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class DanceClientHooks {
	private DanceClientHooks() {
	}

	public static void register() {
		DanceStyles.bootstrap();
		DanceCharts.registerReloadListener();
		ClientPlayNetworking.registerGlobalReceiver(DanceSyncS2CPayload.TYPE, (payload, context) ->
				context.client().execute(() -> DanceManager.onServerSync(payload)));
		ClientTickEvents.END_CLIENT_TICK.register(client -> DanceManager.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DanceManager.clear());
	}
}
