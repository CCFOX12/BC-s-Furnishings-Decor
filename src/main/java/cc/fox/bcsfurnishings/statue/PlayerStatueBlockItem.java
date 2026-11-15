package cc.fox.bcsfurnishings.statue;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PlayerStatueBlockItem extends BlockItem implements GeoItem {
	private static final String CLIENT_HOOKS = "cc.fox.bcsfurnishings.client.statue.PlayerStatueItemRenderers";
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public PlayerStatueBlockItem(PlayerStatueBlock block, Item.Properties properties) {
		super(block, properties);
	}

	public boolean isSlim() {
		return getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
	}

	@Override
	public Component getName(ItemStack stack) {
		if (stack.get(DataComponents.PROFILE) != null) {
			return Component.translatable("block.bcs_furnishings.player_statue");
		}
		return Component.translatable(isSlim()
				? "item.bcs_furnishings.player_statue.alex"
				: "item.bcs_furnishings.player_statue.steve");
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			Item.TooltipContext context,
			TooltipDisplay display,
			Consumer<Component> tooltip,
			TooltipFlag flag
	) {
		PlayerStatueTooltips.appendItem(stack, tooltip);
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		try {
			Class<?> hooks = Class.forName(CLIENT_HOOKS);
			Method accept = hooks.getMethod("accept", PlayerStatueBlockItem.class, Consumer.class);
			accept.invoke(null, this, consumer);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException("Player statue item renderer is client-only", exception);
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
