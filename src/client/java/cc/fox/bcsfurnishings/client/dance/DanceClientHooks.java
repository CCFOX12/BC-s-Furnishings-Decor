package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.dance.style.DanceStyles;
import cc.fox.bcsfurnishings.dance.BcsFurnishingsParticles;
import cc.fox.bcsfurnishings.dance.DanceSyncS2CPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

public final class DanceClientHooks {
	private DanceClientHooks() {
	}

	public static void register() {
		DanceStyles.bootstrap();
		ParticleFactoryRegistry.getInstance().register(
				BcsFurnishingsParticles.CHRISTMAS_FIREFLY, ChristmasFireflyParticle.Provider::new);
		DanceCharts.registerReloadListener();
		ClientPlayNetworking.registerGlobalReceiver(DanceSyncS2CPayload.TYPE, (payload, context) ->
				context.client().execute(() -> DanceManager.onServerSync(payload)));
		ClientTickEvents.END_CLIENT_TICK.register(client -> DanceManager.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DanceManager.clear());
	}
}
