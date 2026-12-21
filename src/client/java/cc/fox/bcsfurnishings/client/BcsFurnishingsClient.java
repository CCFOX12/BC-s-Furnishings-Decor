package cc.fox.bcsfurnishings.client;

import cc.fox.bcsfurnishings.client.dance.DanceClientHooks;
import cc.fox.bcsfurnishings.client.decor.DecorClientHooks;
import cc.fox.bcsfurnishings.client.doll.DollClientHooks;
import cc.fox.bcsfurnishings.client.head.BallClientHooks;
import cc.fox.bcsfurnishings.client.fashion.FashionClientHooks;
import cc.fox.bcsfurnishings.client.gacha.GachaClientHooks;
import cc.fox.bcsfurnishings.client.headgenerator.HeadGeneratorClient;
import cc.fox.bcsfurnishings.client.notice.NoticeClientHooks;
import cc.fox.bcsfurnishings.client.profile.ClientSkinCache;
import cc.fox.bcsfurnishings.client.statue.PlayerStatueClientHooks;
import net.fabricmc.api.ClientModInitializer;

public class BcsFurnishingsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientSkinCache.register();
		DollClientHooks.register();
		BallClientHooks.register();
		DanceClientHooks.register();
		FashionClientHooks.register();
		HeadGeneratorClient.register();
		GachaClientHooks.register();
		DecorClientHooks.register();
		PlayerStatueClientHooks.register();
		NoticeClientHooks.register();
	}
}
