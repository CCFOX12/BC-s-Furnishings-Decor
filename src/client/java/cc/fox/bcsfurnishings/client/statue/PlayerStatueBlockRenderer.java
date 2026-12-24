package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.client.fashion.FashionHeadGeoRenderer;
import cc.fox.bcsfurnishings.client.mixin.EntityRenderDispatcherAccessor;
import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import cc.fox.bcsfurnishings.fashion.FashionTags;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatuePoses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SkullBlock.Types;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class PlayerStatueBlockRenderer implements BlockEntityRenderer<PlayerStatueBlockEntity, PlayerStatueRenderState> {
	private static final Vec3 NAME_TAG_ATTACHMENT = new Vec3(0.5, 1.8, 0.5);
	private static @Nullable EquipmentLayerRenderer equipmentRenderer;
	private final ItemModelResolver itemModelResolver;
	private final PlayerSkinRenderCache playerSkinRenderCache;
	private final StatuePlayerModel wideBody;
	private final StatuePlayerModel slimBody;
	private final ArmorModelSet<StatueArmorModel> wideArmor;
	private final ArmorModelSet<StatueArmorModel> slimArmor;
	private final Function<SkullBlock.Type, net.minecraft.client.model.object.skull.SkullModelBase> skullModels;

	public PlayerStatueBlockRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
		this.playerSkinRenderCache = context.playerSkinRenderCache();
		this.wideBody = new StatuePlayerModel(context.bakeLayer(ModelLayers.PLAYER), false);
		this.slimBody = new StatuePlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
		this.wideArmor = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.entityModelSet(), StatueArmorModel::new);
		this.slimArmor = ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.entityModelSet(), StatueArmorModel::new);
		this.skullModels = Util.memoize(type -> SkullBlockRenderer.createModel(context.entityModelSet(), type));
	}

	public static void clearEquipmentRenderer() {
		equipmentRenderer = null;
	}

	private static EquipmentLayerRenderer equipmentRenderer() {
		if (equipmentRenderer == null) {
			Minecraft minecraft = Minecraft.getInstance();
			equipmentRenderer = new EquipmentLayerRenderer(
					((EntityRenderDispatcherAccessor) minecraft.getEntityRenderDispatcher()).bcsfurnishings$equipmentAssets(),
					minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.ARMOR_TRIMS)
			);
		}
		return equipmentRenderer;
	}

	@Override
	public PlayerStatueRenderState createRenderState() {
		return new PlayerStatueRenderState();
	}

	@Override
	public void extractRenderState(
			PlayerStatueBlockEntity blockEntity,
			PlayerStatueRenderState state,
			float partialTick,
			Vec3 cameraPos,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay
	) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, crumblingOverlay);
		state.facing = blockEntity.getBlockState().getValue(PlayerStatueBlock.FACING);
		populateStatueState(blockEntity, state, packedLight(blockEntity));
		state.distanceToCameraSq = Vec3.atBottomCenterOf(blockEntity.getBlockPos()).distanceToSqr(cameraPos);
		if (blockEntity.getCustomName() != null && state.distanceToCameraSq < 4096.0) {
			state.nameTag = blockEntity.getCustomName();
		} else {
			state.nameTag = null;
		}
	}

	public void populateStatueState(PlayerStatueBlockEntity blockEntity, PlayerStatueRenderState state, int lightCoords) {
		boolean slim = blockEntity.getBlockState().getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		state.slim = slim;
		state.glowing = blockEntity.isGlowing();
		state.pose = PlayerStatuePoses.clamp(blockEntity.getPose());
		state.skinTexture = PlayerStatueSkinCache.textureFor(blockEntity);
		state.humanoidState.pose = state.pose;
		state.lightCoords = lightCoords;
		extractArmor(blockEntity, state);
		extractHands(blockEntity, state);
	}

	private int packedLight(PlayerStatueBlockEntity blockEntity) {
		if (blockEntity.isGlowing()) {
			return LightTexture.FULL_BRIGHT;
		}
		Level level = blockEntity.getLevel();
		BlockPos pos = blockEntity.getBlockPos();
		if (level == null) {
			return stateFallbackLight();
		}
		int block = Math.max(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.BLOCK, pos.above()));
		int sky = Math.max(level.getBrightness(LightLayer.SKY, pos), level.getBrightness(LightLayer.SKY, pos.above()));
		return LightTexture.pack(block, sky);
	}

	private static int stateFallbackLight() {
		return LightTexture.pack(0, 15);
	}

	private void extractArmor(PlayerStatueBlockEntity blockEntity, PlayerStatueRenderState state) {
		state.headArmor = ItemStack.EMPTY;
		state.chestArmor = ItemStack.EMPTY;
		state.legsArmor = ItemStack.EMPTY;
		state.feetArmor = ItemStack.EMPTY;
		state.wornHeadType = null;
		state.wornHeadProfile = null;
		state.headFashionModel = null;
		state.headItemState.clear();
		copyArmor(blockEntity, EquipmentSlot.CHEST, stack -> state.chestArmor = stack);
		copyArmor(blockEntity, EquipmentSlot.LEGS, stack -> state.legsArmor = stack);
		copyArmor(blockEntity, EquipmentSlot.FEET, stack -> state.feetArmor = stack);
		ItemStack head = blockEntity.getEquipment(EquipmentSlot.HEAD);
		if (head.getItem() instanceof FashionModelItem modelItem) {
			state.headFashionModel = modelItem;
			return;
		}
		if (head.is(FashionTags.ITEMS)) {
			return;
		}
		if (HumanoidArmorLayer.shouldRender(head, EquipmentSlot.HEAD)) {
			state.headArmor = head;
			return;
		}
		if (head.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof AbstractSkullBlock skull) {
			state.wornHeadType = skull.getType();
			state.wornHeadProfile = head.get(DataComponents.PROFILE);
			return;
		}
		if (!head.isEmpty()) {
			this.itemModelResolver.updateForTopItem(
					state.headItemState,
					head,
					ItemDisplayContext.HEAD,
					blockEntity.getLevel(),
					null,
					(int) blockEntity.getBlockPos().asLong()
			);
		}
	}

	private static void copyArmor(PlayerStatueBlockEntity blockEntity, EquipmentSlot slot, java.util.function.Consumer<ItemStack> setter) {
		ItemStack stack = blockEntity.getEquipment(slot);
		if (HumanoidArmorLayer.shouldRender(stack, slot)) {
			setter.accept(stack);
		}
	}

	private void extractHands(PlayerStatueBlockEntity blockEntity, PlayerStatueRenderState state) {
		state.rightHandState.clear();
		state.leftHandState.clear();
		int seed = (int) blockEntity.getBlockPos().asLong();
		ItemStack main = blockEntity.getEquipment(EquipmentSlot.MAINHAND);
		ItemStack off = blockEntity.getEquipment(EquipmentSlot.OFFHAND);
		if (!main.isEmpty()) {
			this.itemModelResolver.updateForTopItem(
					state.rightHandState, main, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, blockEntity.getLevel(), null, seed
			);
		}
		if (!off.isEmpty()) {
			this.itemModelResolver.updateForTopItem(
					state.leftHandState, off, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, blockEntity.getLevel(), null, seed + 1
			);
		}
	}

	@Override
	public void submit(
			PlayerStatueRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			CameraRenderState cameraRenderState
	) {
		poseStack.pushPose();
		poseStack.translate(0.5, 0.0, 0.5);
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()));
		submitStatueFigure(state, poseStack, collector);
		poseStack.popPose();
		if (state.nameTag != null) {
			collector.submitNameTag(
					poseStack,
					NAME_TAG_ATTACHMENT,
					0,
					state.nameTag,
					true,
					state.lightCoords,
					state.distanceToCameraSq,
					cameraRenderState
			);
		}
	}

	public void submitStatueFigure(PlayerStatueRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
		StatuePlayerModel body = state.slim ? this.slimBody : this.wideBody;
		ArmorModelSet<StatueArmorModel> armor = state.slim ? this.slimArmor : this.wideArmor;
		poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
		poseStack.translate(0.0F, -1.501F, 0.0F);
		body.setupAnim(state.humanoidState);
		collector.submitModel(
				body,
				state.humanoidState,
				poseStack,
				RenderTypes.entityTranslucent(state.skinTexture),
				state.lightCoords,
				OverlayTexture.NO_OVERLAY,
				-1,
				null,
				0,
				state.breakProgress
		);
		submitArmor(state, poseStack, collector, armor, EquipmentSlot.CHEST, state.chestArmor);
		submitArmor(state, poseStack, collector, armor, EquipmentSlot.LEGS, state.legsArmor);
		submitArmor(state, poseStack, collector, armor, EquipmentSlot.FEET, state.feetArmor);
		submitArmor(state, poseStack, collector, armor, EquipmentSlot.HEAD, state.headArmor);
		submitHeadItem(state, poseStack, collector, body);
		submitHandItem(state, poseStack, collector, body, HumanoidArm.RIGHT, state.rightHandState);
		submitHandItem(state, poseStack, collector, body, HumanoidArm.LEFT, state.leftHandState);
	}

	private void submitArmor(
			PlayerStatueRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			ArmorModelSet<StatueArmorModel> armor,
			EquipmentSlot slot,
			ItemStack stack
	) {
		if (stack.isEmpty()) {
			return;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.assetId().isEmpty()) {
			return;
		}
		StatueArmorModel model = armor.get(slot);
		model.setupAnim(state.humanoidState);
		equipmentRenderer().renderLayers(
				slot == EquipmentSlot.LEGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID,
				equippable.assetId().orElseThrow(),
				model,
				state.humanoidState,
				stack,
				poseStack,
				collector,
				state.lightCoords,
				0
		);
	}

	private void submitHeadItem(
			PlayerStatueRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			StatuePlayerModel body
	) {
		if (state.wornHeadType == null && state.headItemState.isEmpty() && state.headFashionModel == null) {
			return;
		}
		poseStack.pushPose();
		body.root().translateAndRotate(poseStack);
		body.translateToHead(poseStack);
		if (state.headFashionModel != null) {
			FashionHeadGeoRenderer.render(
					state.headFashionModel,
					poseStack,
					collector,
					state.lightCoords,
					OverlayTexture.NO_OVERLAY
			);
		} else if (state.wornHeadType != null) {
			poseStack.translate(0.0F, 0.0F, 0.0F);
			poseStack.scale(1.1875F, -1.1875F, -1.1875F);
			poseStack.translate(-0.5, 0.0, -0.5);
			SkullBlockRenderer.submitSkull(
					null,
					180.0F,
					0.0F,
					poseStack,
					collector,
					state.lightCoords,
					this.skullModels.apply(state.wornHeadType),
					skullRenderType(state),
					0,
					null
			);
		} else {
			CustomHeadLayer.translateToHead(poseStack, CustomHeadLayer.Transforms.DEFAULT);
			state.headItemState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		}
		poseStack.popPose();
	}

	private RenderType skullRenderType(PlayerStatueRenderState state) {
		if (state.wornHeadType == Types.PLAYER && state.wornHeadProfile != null) {
			return this.playerSkinRenderCache.getOrDefault(state.wornHeadProfile).renderType();
		}
		return SkullBlockRenderer.getSkullRenderType(state.wornHeadType, null);
	}

	private static void submitHandItem(
			PlayerStatueRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			StatuePlayerModel body,
			HumanoidArm arm,
			net.minecraft.client.renderer.item.ItemStackRenderState handState
	) {
		if (handState.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		body.translateToHand(state.humanoidState, arm, poseStack);
		poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
		boolean left = arm == HumanoidArm.LEFT;
		poseStack.translate((left ? -1.0F : 1.0F) / 16.0F, 0.125F, -0.625F);
		handState.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 48;
	}

	@Override
	public boolean shouldRender(PlayerStatueBlockEntity blockEntity, Vec3 cameraPos) {
		double range = this.getViewDistance();
		return Vec3.atCenterOf(blockEntity.getBlockPos()).closerThan(cameraPos, range)
				|| Vec3.atCenterOf(blockEntity.getBlockPos().above()).closerThan(cameraPos, range);
	}
}
