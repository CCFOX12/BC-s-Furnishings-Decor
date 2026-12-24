package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock.Type;
import org.jspecify.annotations.Nullable;

public class PlayerStatueRenderState extends BlockEntityRenderState {
	public final StatueHumanoidState humanoidState = new StatueHumanoidState();
	public Direction facing = Direction.NORTH;
	public boolean slim;
	public boolean glowing;
	public Identifier skinTexture = PlayerStatueSkinCache.defaultSkin(false);
	public int pose;
	public ItemStack headArmor = ItemStack.EMPTY;
	public ItemStack chestArmor = ItemStack.EMPTY;
	public ItemStack legsArmor = ItemStack.EMPTY;
	public ItemStack feetArmor = ItemStack.EMPTY;
	public @Nullable Type wornHeadType;
	public @Nullable ResolvableProfile wornHeadProfile;
	public @Nullable FashionModelItem headFashionModel;
	public final ItemStackRenderState headItemState = new ItemStackRenderState();
	public final ItemStackRenderState rightHandState = new ItemStackRenderState();
	public final ItemStackRenderState leftHandState = new ItemStackRenderState();
	public @Nullable Component nameTag;
	public double distanceToCameraSq;

	public static class StatueHumanoidState extends AvatarRenderState {
		public int pose;
	}
}
