package cc.fox.bcsfurnishings.notice;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NoticePaperItem extends Item implements GeoItem {
	private static final String CLIENT_HOOKS = "cc.fox.bcsfurnishings.client.notice.NoticePaperItemRenderers";
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public NoticePaperItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!NoticeContent.isSealed(context.getItemInHand())) {
			return InteractionResult.PASS;
		}
		Direction face = context.getClickedFace();
		if (!face.getAxis().isHorizontal()) {
			return InteractionResult.FAIL;
		}
		BlockPos hangPos = context.getClickedPos().relative(face);
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player != null && !player.mayUseItemAt(hangPos, face, stack)) {
			return InteractionResult.FAIL;
		}
		Level level = context.getLevel();
		NoticePaperEntity entity = new NoticePaperEntity(level, hangPos, face);
		NoticeContent content = NoticeContent.of(stack);
		if (content != null) {
			entity.setContent(content);
		}
		if (!entity.survives()) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			entity.playPlacementSound();
			level.addFreshEntity(entity);
			level.gameEvent(player, GameEvent.ENTITY_PLACE, hangPos);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty()) {
			return InteractionResult.FAIL;
		}
		if (level.isClientSide()) {
			int slot = hand == InteractionHand.OFF_HAND
					? Inventory.SLOT_OFFHAND
					: player.getInventory().getSelectedSlot();
			NoticeClientOpen.HAND.open(held, hand, slot);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		try {
			Class<?> hooks = Class.forName(CLIENT_HOOKS);
			Method accept = hooks.getMethod("accept", NoticePaperItem.class, Consumer.class);
			accept.invoke(null, this, consumer);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException("Notice paper item renderer is client-only", exception);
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
