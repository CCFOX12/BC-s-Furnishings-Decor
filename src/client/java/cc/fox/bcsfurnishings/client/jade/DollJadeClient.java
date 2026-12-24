package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.decor.DisplayStandBlock;
import cc.fox.bcsfurnishings.decor.FenceLeadKnotEntity;
import cc.fox.bcsfurnishings.doll.DollBlock;
import cc.fox.bcsfurnishings.head.BallHeadBlock;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlock;
import cc.fox.bcsfurnishings.notice.NoticePaperEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import snownee.jade.api.IWailaClientRegistration;

public final class DollJadeClient {
	private DollJadeClient() {
	}

	public static void register(IWailaClientRegistration registration) {
		registration.registerBlockComponent(DollJadeProvider.INSTANCE, DollBlock.class);
		registration.registerBlockComponent(DollJadeProvider.INSTANCE, BallHeadBlock.class);
		registration.registerBlockComponent(HeadGeneratorJadeProvider.INSTANCE, HeadGeneratorBlock.class);
		registration.registerBlockComponent(PlayerStatueJadeProvider.INSTANCE, PlayerStatueBlock.class);
		registration.registerBlockComponent(DisplayStandJadeProvider.INSTANCE, DisplayStandBlock.class);
		registration.registerEntityComponent(NoticePaperJadeProvider.INSTANCE, NoticePaperEntity.class);
		registration.registerEntityComponent(FenceLeadJadeProvider.INSTANCE, FenceLeadKnotEntity.class);
	}
}
