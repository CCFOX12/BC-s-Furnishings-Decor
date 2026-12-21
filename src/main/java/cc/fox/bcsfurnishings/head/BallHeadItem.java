package cc.fox.bcsfurnishings.head;

import cc.fox.bcsfurnishings.fashion.FashionSlots;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BallHeadItem extends BlockItem implements GeoItem {
	private static final String CLIENT_HOOKS = "cc.fox.bcsfurnishings.client.head.BallHeadItemRenderers";
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public BallHeadItem(BallHeadBlock block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return FashionSlots.equipToCosmetic(
				level, player, hand, EquipmentSlot.HEAD, false, false, null, SoundEvents.ARMOR_EQUIP_GENERIC.value());
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		try {
			Class<?> hooks = Class.forName(CLIENT_HOOKS);
			Method accept = hooks.getMethod("accept", BallHeadItem.class, Consumer.class);
			accept.invoke(null, this, consumer);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException("Ball head item renderer is client-only", exception);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(test -> PlayState.STOP));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
