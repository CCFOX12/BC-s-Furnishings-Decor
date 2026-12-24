package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionRegion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;

/**
 * Orthogonal inventory / hand / drop icon. Five PlayerModel instances freeze
 * {@link ModelPart#visible} because {@code SubmitNodeCollector.submitModelPart}
 * stores the part reference and draws later.
 *
 * <p>Yaw: {@code PlayerModel.createMesh} puts {@code left_arm} at
 * {@code PartPose.offset(5, 2, 0)} so player-left is {@code +X}. After
 * {@code scale(-s, -s, s)} (applied to vertices before yaw), {@code +X}
 * faces the camera at {@code yaw = 90}. Body uses {@code 180} so {@code -Z}
 * (front) faces the camera. Legs: pivot Y=12px → 0.75, cube +12px → maxY 1.5,
 * so {@code +Y} is toward the feet.
 * Overlay cubes ({@code hat}, {@code jacket}, {@code *Sleeve}, {@code *Pants})
 * are children of {@code head}/{@code body}/{@code *Arm}/{@code *Leg}; extents
 * come from those parents only.
 */
public final class FashionItemRenderer implements SpecialModelRenderer<ItemStack> {
	private static final float SLOT = 1.0F;
	private static final float PIXEL = 1.0F / 16.0F;
	private final PlayerModel headModel;
	private final PlayerModel chestModel;
	private final PlayerModel longTopModel;
	private final PlayerModel legsModel;
	private final PlayerModel feetModel;
	private final FramedPose headPose;
	private final FramedPose chestPose;
	private final FramedPose[] longTopPoses;
	private final FramedPose[] legsPoses;
	private final FramedPose[] feetPoses;

	public FashionItemRenderer(EntityModelSet models) {
		this.headModel = bake(models, FashionRegion.HEAD);
		this.chestModel = bake(models, FashionRegion.CHEST);
		this.longTopModel = bake(models, FashionRegion.LONG_TOP);
		this.legsModel = bake(models, FashionRegion.LEGS);
		this.feetModel = bake(models, FashionRegion.FEET);
		this.headPose = frame(this.headModel, FashionRegion.HEAD, FashionRegion.DEFAULT_BOOT_ROWS);
		this.chestPose = frame(this.chestModel, FashionRegion.CHEST, FashionRegion.DEFAULT_BOOT_ROWS);
		this.longTopPoses = new FramedPose[12];
		this.legsPoses = new FramedPose[12];
		this.feetPoses = new FramedPose[12];
		for (int boot = 1; boot <= 11; boot++) {
			this.longTopPoses[boot] = frame(this.longTopModel, FashionRegion.LONG_TOP, boot);
			this.legsPoses[boot] = frame(this.legsModel, FashionRegion.LEGS, boot);
			this.feetPoses[boot] = frame(this.feetModel, FashionRegion.FEET, boot);
		}
	}

	@Override
	public ItemStack extractArgument(ItemStack stack) {
		return stack.copyWithCount(1);
	}

	@Override
	public void submit(
			ItemStack stack,
			ItemDisplayContext context,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int packedOverlay,
			boolean hasFoil,
			int outlineColor
	) {
		FashionEntry entry = FashionCatalog.of(stack);
		if (entry == null) {
			return;
		}
		Identifier texture = FashionSkinCache.clothingTexture(stack, false);
		if (texture == null) {
			return;
		}
		PlayerModel model = modelFor(entry.region());
		FramedPose pose = poseFor(entry);
		int light = context == ItemDisplayContext.GUI ? LightTexture.FULL_BRIGHT : packedLight;
		poseStack.pushPose();
		try {
			applyItemCube(poseStack, pose, yawDegrees(entry.region()));
			collector.submitModelPart(
					model.root(),
					poseStack,
					RenderTypes.entityTranslucent(texture),
					light,
					packedOverlay,
					null,
					false,
					hasFoil,
					-1,
					null,
					outlineColor
			);
		} finally {
			poseStack.popPose();
		}
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		PoseStack pose = new PoseStack();
		emitExtents(pose, this.headModel, this.headPose, FashionRegion.HEAD, output);
		emitExtents(pose, this.chestModel, this.chestPose, FashionRegion.CHEST, output);
		emitExtents(pose, this.longTopModel, this.longTopPoses[FashionRegion.DEFAULT_BOOT_ROWS], FashionRegion.LONG_TOP, output);
		emitExtents(pose, this.legsModel, this.legsPoses[FashionRegion.DEFAULT_BOOT_ROWS], FashionRegion.LEGS, output);
		emitExtents(pose, this.feetModel, this.feetPoses[FashionRegion.DEFAULT_BOOT_ROWS], FashionRegion.FEET, output);
	}

	private static void emitExtents(
			PoseStack pose,
			PlayerModel model,
			FramedPose framed,
			FashionRegion region,
			Consumer<Vector3fc> output
	) {
		pose.pushPose();
		applyItemCube(pose, framed, yawDegrees(region));
		for (ModelPart part : visibleParts(model, region)) {
			part.getExtentsForGui(pose, output);
		}
		pose.popPose();
	}

	private static void applyItemCube(PoseStack poseStack, FramedPose pose, float yaw) {
		poseStack.translate(0.5F, 0.5F, 0.5F);
		poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
		poseStack.scale(-pose.scale(), -pose.scale(), pose.scale());
		poseStack.translate(-pose.cx(), -pose.cy(), -pose.cz());
	}

	private PlayerModel modelFor(FashionRegion region) {
		return switch (region) {
			case HEAD -> this.headModel;
			case CHEST, FULL_BODY, ALL -> this.chestModel;
			case LONG_TOP -> this.longTopModel;
			case FEET -> this.feetModel;
			case LEGS -> this.legsModel;
		};
	}

	private FramedPose poseFor(FashionEntry entry) {
		int boot = entry.bootRows();
		return switch (entry.region()) {
			case HEAD -> this.headPose;
			case CHEST, FULL_BODY, ALL -> this.chestPose;
			case LONG_TOP -> this.longTopPoses[boot];
			case LEGS -> this.legsPoses[boot];
			case FEET -> this.feetPoses[boot];
		};
	}

	private static float yawDegrees(FashionRegion region) {
		return region == FashionRegion.HEAD ? 90.0F : 180.0F;
	}

	private static float fillFraction(FashionRegion region) {
		return switch (region) {
			case HEAD, FEET -> 0.80F;
			default -> 0.85F;
		};
	}

	private static PlayerModel bake(EntityModelSet models, FashionRegion region) {
		PlayerModel model = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER), false);
		model.resetPose();
		for (ModelPart part : model.root().getAllParts()) {
			part.visible = false;
		}
		model.root().visible = true;
		switch (region) {
			case HEAD -> {
				model.head.visible = true;
				model.hat.visible = true;
			}
			case CHEST, FULL_BODY, ALL -> {
				model.body.visible = true;
				model.jacket.visible = true;
				model.rightArm.visible = true;
				model.rightSleeve.visible = true;
				model.leftArm.visible = true;
				model.leftSleeve.visible = true;
			}
			case LONG_TOP -> {
				model.body.visible = true;
				model.jacket.visible = true;
				model.rightArm.visible = true;
				model.rightSleeve.visible = true;
				model.leftArm.visible = true;
				model.leftSleeve.visible = true;
				model.rightLeg.visible = true;
				model.rightPants.visible = true;
				model.leftLeg.visible = true;
				model.leftPants.visible = true;
			}
			case LEGS, FEET -> {
				model.rightLeg.visible = true;
				model.rightPants.visible = true;
				model.leftLeg.visible = true;
				model.leftPants.visible = true;
			}
		}
		return model;
	}

	private static FramedPose frame(PlayerModel model, FashionRegion region, int bootRows) {
		Bounds bounds = measure(model, region, bootRows);
		if (!bounds.valid()) {
			return FramedPose.IDENTITY;
		}
		float span = bounds.span();
		float fill = fillFraction(region);
		float scale = span > 0.001F ? (SLOT * fill) / span : 1.0F;
		return new FramedPose(bounds.cx, bounds.cy, bounds.cz, scale);
	}

	private static Bounds measure(PlayerModel model, FashionRegion region, int bootRows) {
		Bounds bounds = new Bounds();
		PoseStack pose = new PoseStack();
		for (ModelPart part : visibleParts(model, region)) {
			part.getExtentsForGui(pose, bounds::accept);
		}
		if (!bounds.valid()) {
			return bounds;
		}
		if (region == FashionRegion.LEGS) {
			bounds.maxY = Math.min(bounds.maxY, bounds.minY + Math.max(PIXEL, (12.0F - bootRows) * PIXEL));
		} else if (region == FashionRegion.FEET) {
			bounds.minY = Math.max(bounds.minY, bounds.maxY - Math.max(PIXEL, bootRows * PIXEL));
		} else if (region == FashionRegion.LONG_TOP) {
			bounds.maxY = Math.min(bounds.maxY, bounds.maxY - Math.max(0.0F, bootRows * PIXEL));
		}
		return bounds;
	}

	private static ModelPart[] visibleParts(PlayerModel model, FashionRegion region) {
		return switch (region) {
			case HEAD -> new ModelPart[]{model.head};
			case CHEST, FULL_BODY, ALL -> new ModelPart[]{
					model.body, model.rightArm, model.leftArm
			};
			case LONG_TOP -> new ModelPart[]{
					model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg
			};
			case LEGS, FEET -> new ModelPart[]{
					model.rightLeg, model.leftLeg
			};
		};
	}

	private record FramedPose(float cx, float cy, float cz, float scale) {
		private static final FramedPose IDENTITY = new FramedPose(0.0F, 0.0F, 0.0F, 1.0F);
	}

	private static final class Bounds {
		private float minX = Float.POSITIVE_INFINITY;
		private float minY = Float.POSITIVE_INFINITY;
		private float minZ = Float.POSITIVE_INFINITY;
		private float maxX = Float.NEGATIVE_INFINITY;
		private float maxY = Float.NEGATIVE_INFINITY;
		private float maxZ = Float.NEGATIVE_INFINITY;
		private float cx;
		private float cy;
		private float cz;

		private void accept(Vector3fc vertex) {
			this.minX = Math.min(this.minX, vertex.x());
			this.minY = Math.min(this.minY, vertex.y());
			this.minZ = Math.min(this.minZ, vertex.z());
			this.maxX = Math.max(this.maxX, vertex.x());
			this.maxY = Math.max(this.maxY, vertex.y());
			this.maxZ = Math.max(this.maxZ, vertex.z());
		}

		private boolean valid() {
			return this.minX != Float.POSITIVE_INFINITY;
		}

		private float span() {
			finish();
			return Math.max(this.maxX - this.minX, Math.max(this.maxY - this.minY, this.maxZ - this.minZ));
		}

		private void finish() {
			this.cx = (this.minX + this.maxX) * 0.5F;
			this.cy = (this.minY + this.maxY) * 0.5F;
			this.cz = (this.minZ + this.maxZ) * 0.5F;
		}
	}

	public record Unbaked() implements SpecialModelRenderer.Unbaked {
		public static final Unbaked INSTANCE = new Unbaked();
		public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(INSTANCE);

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public SpecialModelRenderer<?> bake(BakingContext context) {
			return new FashionItemRenderer(context.entityModelSet());
		}
	}
}
