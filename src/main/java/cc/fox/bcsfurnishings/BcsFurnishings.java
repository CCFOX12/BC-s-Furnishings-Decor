package cc.fox.bcsfurnishings;

import cc.fox.bcsfurnishings.doll.DollBlocks;
import cc.fox.bcsfurnishings.fashion.FashionItems;
import cc.fox.bcsfurnishings.fashion.FashionShipping;
import cc.fox.bcsfurnishings.dance.BcsFurnishingsParticles;
import cc.fox.bcsfurnishings.dance.DanceSync;
import cc.fox.bcsfurnishings.dance.JingleBellRockDisc;
import cc.fox.bcsfurnishings.head.BallHeads;
import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import cc.fox.bcsfurnishings.recipe.DollIngredients;
import cc.fox.bcsfurnishings.craft.CraftEnchantments;
import cc.fox.bcsfurnishings.plant.PlantFreeze;
import cc.fox.bcsfurnishings.decor.DecorBlocks;
import cc.fox.bcsfurnishings.notice.NoticeBlocks;
import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import cc.fox.bcsfurnishings.trim.ArmorTrimItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BcsFurnishings implements ModInitializer {
	public static final String MOD_ID = "bcs_furnishings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		DollIngredients.register();
		DollBlocks.register();
		BallHeads.register();
		JingleBellRockDisc.register();
		BcsFurnishingsParticles.register();
		DanceSync.register();
		FashionItems.register();
		HeadGeneratorBlocks.register();
		GachaBlocks.register();
		PlayerStatueBlocks.register();
		NoticeBlocks.register();
		DecorBlocks.register();
		CraftEnchantments.register();
		PlantFreeze.register();
		ArmorTrimItems.register();
		PlayerProfiles.register();
		LOGGER.info("BC's Furnishings & Decor loaded {} dolls, {} phase-2 dolls, {} ball heads, {} fashion items (player-facing {})",
				DollBlocks.items().size(), DollBlocks.phase2Items().size(), BallHeads.items().size(), FashionItems.items().size(),
				FashionShipping.VISIBLE ? "on" : "hidden");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
