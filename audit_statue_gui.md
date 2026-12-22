# 玩家雕像装备 GUI 只读审计

只读汇总。未改项目代码、Mixin、配置、资源或文档，未编译模组。

- Vineflower 1.11.1 / Loom Mojmap clientOnly + common jars
  `minecraft-clientOnly-5162211503-1.21.11-loom.mappings.1_21_11.layered+hash.253056520-v2.jar` / `minecraft-common-5162211503-1.21.11-loom.mappings.1_21_11.layered+hash.253056520-v2.jar`
- Fabric API 0.141.6+1.21.11：Loom remapped sources（Mojmap） `fabric-screen-handler-api-v1` + `fabric-rendering-v1`

---

## 一、本仓库现有 GUI / Screen / Menu 参考

### 1. 文件名包含 Screen 或 Menu 的 `.java`

- `src/client/java/cc/fox/bcsfurnishings/client/decor/DisplayStandConfigScreen.java`
- `src/client/java/cc/fox/bcsfurnishings/client/headgenerator/HeadGeneratorScreen.java`
- `src/client/java/cc/fox/bcsfurnishings/client/mixin/AbstractContainerMenuLastSlotsAccessor.java`
- `src/client/java/cc/fox/bcsfurnishings/client/mixin/InventoryScreenFashionMixin.java`
- `src/client/java/cc/fox/bcsfurnishings/client/notice/NoticeEditScreen.java`
- `src/client/java/cc/fox/bcsfurnishings/client/notice/NoticeReadScreen.java`
- `src/main/java/cc/fox/bcsfurnishings/mixin/AbstractContainerMenuTrinketSyncMixin.java`
- `src/main/java/cc/fox/bcsfurnishings/mixin/AnvilMenuMixin.java`
- `src/main/java/cc/fox/bcsfurnishings/mixin/GrindstoneMenuMixin.java`
- `src/main/java/cc/fox/bcsfurnishings/mixin/InventoryMenuCosmeticQuickMoveMixin.java`

说明：本仓库**没有**独立的 `AbstractContainerMenu` / `AbstractContainerScreen` 业务类。 现有 GUI 均直接继承 `Screen`。 继承 `AbstractContainerMenu` / `AbstractContainerScreen` 的只有 Mixin， 按任务要求一并贴出全文。

另：`CreativeInventoryFashionMixin.java` 文件名不含 Screen/Menu， 但 `extends AbstractContainerScreen<...>`，一并收录。

### 2. `DisplayStandConfigScreen` 与 AbstractContainer* Mixin 全文

### `src/client/java/cc/fox/bcsfurnishings/client/decor/DisplayStandConfigScreen.java`

```java
package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlockEntity;
import cc.fox.bcsfurnishings.decor.DisplayStandConfigC2SPayload;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DisplayStandConfigScreen extends Screen {
	private static final int PANEL_WIDTH = 240;
	private static final int PANEL_HEIGHT = 148;
	private static final int SLIDER_WIDTH = 224;
	private static final int BUTTON_WIDTH = 108;
	private static final int YAW_STEPS = 24;

	private final DisplayStandBlockEntity stand;
	private final int originalSpinSpeed;
	private final float originalHeightOffset;
	private final int originalBaseYawDeg;
	private int spinSpeed;
	private float heightOffset;
	private int baseYawDeg;
	private boolean saved;
	private SpinSlider spinSlider;
	private HeightSlider heightSlider;
	private YawSlider yawSlider;

	public DisplayStandConfigScreen(DisplayStandBlockEntity stand) {
		super(Component.translatable("gui.bcs_furnishings.display_stand.title"));
		this.stand = stand;
		this.spinSpeed = stand.getSpinSpeed();
		this.heightOffset = stand.getHeightOffset();
		this.baseYawDeg = stand.getBaseYawDeg();
		this.originalSpinSpeed = this.spinSpeed;
		this.originalHeightOffset = this.heightOffset;
		this.originalBaseYawDeg = this.baseYawDeg;
	}

	@Override
	protected void init() {
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		int sliderX = left + 8;
		this.spinSlider = this.addRenderableWidget(new SpinSlider(sliderX, top + 28, SLIDER_WIDTH, 20));
		this.heightSlider = this.addRenderableWidget(new HeightSlider(sliderX, top + 54, SLIDER_WIDTH, 20));
		this.yawSlider = this.addRenderableWidget(new YawSlider(sliderX, top + 80, SLIDER_WIDTH, 20));
		int buttonY = top + 114;
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.reset"),
				button -> this.resetDefaults()
		).bounds(left + 8, buttonY, BUTTON_WIDTH, 20).build());
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.save"),
				button -> this.save()
		).bounds(left + PANEL_WIDTH - 8 - BUTTON_WIDTH, buttonY, BUTTON_WIDTH, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xC0101010);
		graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF2B2B2B);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		graphics.drawString(this.font, this.title, left + 8, top + 10, 0xFFFFFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		if (!this.saved) {
			this.stand.applyConfig(this.originalSpinSpeed, this.originalHeightOffset, this.originalBaseYawDeg);
		}
		super.removed();
	}

	private void resetDefaults() {
		this.spinSpeed = DisplayStandBlockEntity.DEFAULT_SPIN_SPEED;
		this.heightOffset = DisplayStandBlockEntity.DEFAULT_HEIGHT_OFFSET;
		this.baseYawDeg = this.stand.getPlacedYawDeg();
		if (this.spinSlider != null) {
			this.spinSlider.setFromSpin(this.spinSpeed);
		}
		if (this.heightSlider != null) {
			this.heightSlider.setFromHeight(this.heightOffset);
		}
		if (this.yawSlider != null) {
			this.yawSlider.setFromYaw(this.baseYawDeg);
		}
		this.preview();
	}

	private void save() {
		this.saved = true;
		this.preview();
		ClientPlayNetworking.send(new DisplayStandConfigC2SPayload(
				this.stand.getBlockPos(),
				this.spinSpeed,
				this.heightOffset,
				this.baseYawDeg
		));
		this.onClose();
	}

	private void preview() {
		this.stand.applyConfig(this.spinSpeed, this.heightOffset, this.baseYawDeg);
	}

	private final class SpinSlider extends AbstractSliderButton {
		private SpinSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), DisplayStandConfigScreen.this.spinSpeed / 100.0);
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			if (DisplayStandConfigScreen.this.spinSpeed <= 0) {
				this.setMessage(Component.translatable("gui.bcs_furnishings.display_stand.spin_speed.still"));
				return;
			}
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.spin_speed",
					DisplayStandConfigScreen.this.spinSpeed
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandConfigScreen.this.spinSpeed = (int) Math.round(this.value * DisplayStandBlockEntity.MAX_SPIN_SPEED);
			DisplayStandConfigScreen.this.preview();
		}

		private void setFromSpin(int spinSpeed) {
			this.setValue(spinSpeed / 100.0);
		}
	}

	private final class HeightSlider extends AbstractSliderButton {
		private static final float SPAN = DisplayStandBlockEntity.MAX_HEIGHT_OFFSET - DisplayStandBlockEntity.MIN_HEIGHT_OFFSET;

		private HeightSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), heightToValue(DisplayStandConfigScreen.this.heightOffset));
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.height_offset",
					String.format(Locale.ROOT, "%+.2f", DisplayStandConfigScreen.this.heightOffset)
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandConfigScreen.this.heightOffset = DisplayStandBlockEntity.clampHeightOffset(
					(float) (this.value * SPAN + DisplayStandBlockEntity.MIN_HEIGHT_OFFSET)
			);
			DisplayStandConfigScreen.this.preview();
		}

		private void setFromHeight(float heightOffset) {
			this.setValue(heightToValue(heightOffset));
		}

		private static double heightToValue(float heightOffset) {
			return (heightOffset - DisplayStandBlockEntity.MIN_HEIGHT_OFFSET) / SPAN;
		}
	}

	private final class YawSlider extends AbstractSliderButton {
		private YawSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), yawToValue(DisplayStandConfigScreen.this.baseYawDeg));
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			int step = (int) Math.round(this.value * YAW_STEPS);
			int shown = step * 15;
			this.setMessage(Component.translatable("gui.bcs_furnishings.display_stand.base_yaw", shown));
		}

		@Override
		protected void applyValue() {
			int step = (int) Math.round(this.value * YAW_STEPS);
			DisplayStandConfigScreen.this.baseYawDeg = DisplayStandBlockEntity.clampBaseYawDeg(step * 15);
			DisplayStandConfigScreen.this.preview();
		}

		private void setFromYaw(int yawDeg) {
			this.setValue(yawToValue(yawDeg));
		}

		private static double yawToValue(int yawDeg) {
			return DisplayStandBlockEntity.clampBaseYawDeg(yawDeg) / 360.0;
		}
	}
}
```

### `src/client/java/cc/fox/bcsfurnishings/client/mixin/InventoryScreenFashionMixin.java`

```java
package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.FashionClientHooks;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Survival inventory hide-armor button, parked on the player preview's top-right.
 * Fashion pages / gacha stay hidden; {@code FashionShipping.VISIBLE} is unused here.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenFashionMixin extends AbstractContainerScreen<InventoryMenu> {
	@Unique
	private Button bcsfurnishings$hideArmor;

	protected InventoryScreenFashionMixin(InventoryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "init()V", at = @At("TAIL"))
	private void bcsfurnishings$addHideArmorButton(CallbackInfo ci) {
		this.bcsfurnishings$hideArmor = FashionClientHooks.createHideArmorButton(this.menu, this.leftPos, this.topPos);
		if (this.bcsfurnishings$hideArmor != null) {
			this.addRenderableWidget(this.bcsfurnishings$hideArmor);
		}
	}

	@Inject(method = "containerTick()V", at = @At("TAIL"))
	private void bcsfurnishings$repositionHideArmorButton(CallbackInfo ci) {
		FashionClientHooks.recaptureHideArmorButton(this.bcsfurnishings$hideArmor, this.menu, this.leftPos, this.topPos);
	}
}
```

### `src/client/java/cc/fox/bcsfurnishings/client/mixin/CreativeInventoryFashionMixin.java`

```java
package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.FashionClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creative inventory hide-armor button on the inventory page, below the offhand slot.
 * Fashion pages / gacha stay hidden; {@code FashionShipping.VISIBLE} is unused here.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryFashionMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
	@Shadow
	public abstract boolean isInventoryOpen();

	@Unique
	private Button bcsfurnishings$hideArmor;

	protected CreativeInventoryFashionMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "init()V", at = @At("TAIL"))
	private void bcsfurnishings$addHideArmorButton(CallbackInfo ci) {
		this.bcsfurnishings$hideArmor = FashionClientHooks.createHideArmorButton(this.menu, this.leftPos, this.topPos);
		if (this.bcsfurnishings$hideArmor != null) {
			this.bcsfurnishings$hideArmor.visible = isInventoryOpen();
			this.addRenderableWidget(this.bcsfurnishings$hideArmor);
		}
		this.bcsfurnishings$syncTrinketLastSlots();
	}

	@Inject(method = "containerTick()V", at = @At("TAIL"))
	private void bcsfurnishings$repositionHideArmorButton(CallbackInfo ci) {
		if (this.bcsfurnishings$hideArmor != null) {
			this.bcsfurnishings$hideArmor.visible = isInventoryOpen();
			if (this.bcsfurnishings$hideArmor.visible) {
				FashionClientHooks.recaptureHideArmorButton(this.bcsfurnishings$hideArmor, this.menu, this.leftPos, this.topPos);
			}
		}
		this.bcsfurnishings$syncTrinketLastSlots();
	}

	@Unique
	private void bcsfurnishings$syncTrinketLastSlots() {
		Player player = Minecraft.getInstance().player;
		if (player != null) {
			FashionClientHooks.syncTrinketLastSlots(player.inventoryMenu);
		}
	}
}
```

### `src/main/java/cc/fox/bcsfurnishings/mixin/InventoryMenuCosmeticQuickMoveMixin.java`

```java
package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trinkets {@code PlayerScreenHandlerMixin#quickMove} HEAD-cancels vanilla
 * {@link InventoryMenu#quickMoveStack} for every SurvivalTrinketSlot, mutates
 * the live stack with {@code moveItemStackTo}, and returns that same reference
 * without {@link Slot#setByPlayer} / {@link Slot#onTake}. Cosmetic slots then
 * keep a 0-count leftover and {@code TrinketInventory#setChanged} is a no-op.
 *
 * <p>Priority 1100 so this HEAD injector runs before Trinkets (1000) and only
 * takes over cosmetic slots. Other trinket groups stay on Trinkets' handler.
 * Extends {@link AbstractContainerMenu} so {@code moveItemStackTo} / {@code slots}
 * are inherited; do not {@code @Shadow} parent members onto {@link InventoryMenu}.
 */
@Mixin(value = InventoryMenu.class, priority = 1100)
public abstract class InventoryMenuCosmeticQuickMoveMixin extends AbstractContainerMenu {
	protected InventoryMenuCosmeticQuickMoveMixin() {
		super(null, 0);
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$cosmeticQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		if (index < 0 || index >= this.slots.size()) {
			return;
		}
		Slot slot = this.slots.get(index);
		if (!(slot instanceof SurvivalTrinketSlot trinket)
				|| !"cosmetic".equals(trinket.getType().getName())
				|| !slot.hasItem()) {
			return;
		}
		ItemStack original = slot.getItem();
		ItemStack copy = original.copy();
		if (!this.moveItemStackTo(original, 9, 45, false)) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (original.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, copy);
		} else {
			slot.setChanged();
		}
		if (original.getCount() == copy.getCount()) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		slot.onTake(player, original);
		cir.setReturnValue(copy);
	}
}
```

### `src/main/java/cc/fox/bcsfurnishings/mixin/AbstractContainerMenuTrinketSyncMixin.java`

```java
package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trinkets {@code trinkets$updateTrinketSlots} removes and re-adds
 * {@link SurvivalTrinketSlot}s. Vanilla {@link AbstractContainerMenu#addSlot}
 * always seeds {@code lastSlots} with {@link ItemStack#EMPTY}, so the next
 * {@code broadcastChanges} treats a real item as a change from empty and
 * {@link net.minecraft.client.gui.screens.inventory.CreativeInventoryListener}
 * clones it via {@code handleCreativeModeItemAdd}.
 *
 * <p>Keep {@code lastSlots} aligned with the live trinket stack after rebuild
 * and after a single-slot {@code setItem} packet.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuTrinketSyncMixin {
	@Shadow
	@Final
	private NonNullList<ItemStack> lastSlots;

	@Shadow
	@Final
	public NonNullList<Slot> slots;

	@Inject(method = "addSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/world/inventory/Slot;", at = @At("TAIL"))
	private void bcsfurnishings$trackTrinketLastSlot(Slot slot, CallbackInfoReturnable<Slot> cir) {
		if (slot instanceof SurvivalTrinketSlot) {
			this.lastSlots.set(slot.index, slot.getItem().copy());
		}
	}

	@Inject(method = "setItem(IILnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
	private void bcsfurnishings$trackTrinketSetItem(int slotIndex, int stateId, ItemStack stack, CallbackInfo ci) {
		if (slotIndex >= 0
				&& slotIndex < this.slots.size()
				&& this.slots.get(slotIndex) instanceof SurvivalTrinketSlot) {
			this.lastSlots.set(slotIndex, stack.copy());
		}
	}
}
```

### `src/client/java/cc/fox/bcsfurnishings/client/mixin/AbstractContainerMenuLastSlotsAccessor.java`

```java
package cc.fox.bcsfurnishings.client.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuLastSlotsAccessor {
	@Accessor("lastSlots")
	NonNullList<ItemStack> bcsfurnishings$lastSlots();
}
```

### 3. `src/main/resources/assets/bcs_furnishings/textures/gui/`

目录存在。现有文件：

- `src/main/resources/assets/bcs_furnishings/textures/gui/hide_armor_off.png`
- `src/main/resources/assets/bcs_furnishings/textures/gui/hide_armor_on.png`
- `src/main/resources/assets/bcs_furnishings/textures/gui/notice_paper.png`

---

## 二、1.21.11 原版玩家背包 GUI 与槽位源码

### 2.1 `net.minecraft.world.inventory.InventoryMenu` 全文

盔甲槽：`ArmorSlot(inventory, player, slot, 39 - i, 8, 8 + i * 18, icon)`，i=0..3 对应 HEAD/CHEST/LEGS/FEET。副手槽 `(inventory, 40, 77, 62)`，空槽图标 `container/slot/shield`。

```java
package net.minecraft.world.inventory;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class InventoryMenu extends AbstractCraftingMenu {
   public static final int CONTAINER_ID = 0;
   public static final int RESULT_SLOT = 0;
   private static final int CRAFTING_GRID_WIDTH = 2;
   private static final int CRAFTING_GRID_HEIGHT = 2;
   public static final int CRAFT_SLOT_START = 1;
   public static final int CRAFT_SLOT_COUNT = 4;
   public static final int CRAFT_SLOT_END = 5;
   public static final int ARMOR_SLOT_START = 5;
   public static final int ARMOR_SLOT_COUNT = 4;
   public static final int ARMOR_SLOT_END = 9;
   public static final int INV_SLOT_START = 9;
   public static final int INV_SLOT_END = 36;
   public static final int USE_ROW_SLOT_START = 36;
   public static final int USE_ROW_SLOT_END = 45;
   public static final int SHIELD_SLOT = 45;
   public static final Identifier EMPTY_ARMOR_SLOT_HELMET = Identifier.withDefaultNamespace("container/slot/helmet");
   public static final Identifier EMPTY_ARMOR_SLOT_CHESTPLATE = Identifier.withDefaultNamespace("container/slot/chestplate");
   public static final Identifier EMPTY_ARMOR_SLOT_LEGGINGS = Identifier.withDefaultNamespace("container/slot/leggings");
   public static final Identifier EMPTY_ARMOR_SLOT_BOOTS = Identifier.withDefaultNamespace("container/slot/boots");
   public static final Identifier EMPTY_ARMOR_SLOT_SHIELD = Identifier.withDefaultNamespace("container/slot/shield");
   private static final Map<EquipmentSlot, Identifier> TEXTURE_EMPTY_SLOTS = Map.of(
      EquipmentSlot.FEET,
      EMPTY_ARMOR_SLOT_BOOTS,
      EquipmentSlot.LEGS,
      EMPTY_ARMOR_SLOT_LEGGINGS,
      EquipmentSlot.CHEST,
      EMPTY_ARMOR_SLOT_CHESTPLATE,
      EquipmentSlot.HEAD,
      EMPTY_ARMOR_SLOT_HELMET
   );
   private static final EquipmentSlot[] SLOT_IDS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public final boolean active;
   private final Player owner;

   public InventoryMenu(Inventory inventory, boolean bl, Player player) {
      super(null, 0, 2, 2);
      this.active = bl;
      this.owner = player;
      this.addResultSlot(player, 154, 28);
      this.addCraftingGridSlots(98, 18);

      for (int i = 0; i < 4; i++) {
         EquipmentSlot equipmentSlot = SLOT_IDS[i];
         Identifier identifier = TEXTURE_EMPTY_SLOTS.get(equipmentSlot);
         this.addSlot(new ArmorSlot(inventory, player, equipmentSlot, 39 - i, 8, 8 + i * 18, identifier));
      }

      this.addStandardInventorySlots(inventory, 8, 84);
      this.addSlot(new Slot(inventory, 40, 77, 62) {
         @Override
         public void setByPlayer(ItemStack itemStack, ItemStack itemStack2) {
            player.onEquipItem(EquipmentSlot.OFFHAND, itemStack2, itemStack);
            super.setByPlayer(itemStack, itemStack2);
         }

         @Override
         public Identifier getNoItemIcon() {
            return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
         }
      });
   }

   public static boolean isHotbarSlot(int i) {
      return i >= 36 && i < 45 || i == 45;
   }

   @Override
   public void slotsChanged(Container container) {
      if (this.owner.level() instanceof ServerLevel serverLevel) {
         CraftingMenu.slotChangedCraftingGrid(this, serverLevel, this.owner, this.craftSlots, this.resultSlots, null);
      }
   }

   @Override
   public void removed(Player player) {
      super.removed(player);
      this.resultSlots.clearContent();
      if (!player.level().isClientSide()) {
         this.clearContainer(player, this.craftSlots);
      }
   }

   @Override
   public boolean stillValid(Player player) {
      return true;
   }

   @Override
   public ItemStack quickMoveStack(Player player, int i) {
      ItemStack itemStack = ItemStack.EMPTY;
      Slot slot = this.slots.get(i);
      if (slot.hasItem()) {
         ItemStack itemStack2 = slot.getItem();
         itemStack = itemStack2.copy();
         EquipmentSlot equipmentSlot = player.getEquipmentSlotForItem(itemStack);
         if (i == 0) {
            if (!this.moveItemStackTo(itemStack2, 9, 45, true)) {
               return ItemStack.EMPTY;
            }

            slot.onQuickCraft(itemStack2, itemStack);
         } else if (i >= 1 && i < 5) {
            if (!this.moveItemStackTo(itemStack2, 9, 45, false)) {
               return ItemStack.EMPTY;
            }
         } else if (i >= 5 && i < 9) {
            if (!this.moveItemStackTo(itemStack2, 9, 45, false)) {
               return ItemStack.EMPTY;
            }
         } else if (equipmentSlot.getType() == Type.HUMANOID_ARMOR && !this.slots.get(8 - equipmentSlot.getIndex()).hasItem()) {
            int j = 8 - equipmentSlot.getIndex();
            if (!this.moveItemStackTo(itemStack2, j, j + 1, false)) {
               return ItemStack.EMPTY;
            }
         } else if (equipmentSlot == EquipmentSlot.OFFHAND && !this.slots.get(45).hasItem()) {
            if (!this.moveItemStackTo(itemStack2, 45, 46, false)) {
               return ItemStack.EMPTY;
            }
         } else if (i >= 9 && i < 36) {
            if (!this.moveItemStackTo(itemStack2, 36, 45, false)) {
               return ItemStack.EMPTY;
            }
         } else if (i >= 36 && i < 45) {
            if (!this.moveItemStackTo(itemStack2, 9, 36, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(itemStack2, 9, 45, false)) {
            return ItemStack.EMPTY;
         }

         if (itemStack2.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, itemStack);
         } else {
            slot.setChanged();
         }

         if (itemStack2.getCount() == itemStack.getCount()) {
            return ItemStack.EMPTY;
         }

         slot.onTake(player, itemStack2);
         if (i == 0) {
            player.drop(itemStack2, false);
         }
      }

      return itemStack;
   }

   @Override
   public boolean canTakeItemForPickAll(ItemStack itemStack, Slot slot) {
      return slot.container != this.resultSlots && super.canTakeItemForPickAll(itemStack, slot);
   }

   @Override
   public Slot getResultSlot() {
      return this.slots.get(0);
   }

   @Override
   public List<Slot> getInputGridSlots() {
      return this.slots.subList(1, 5);
   }

   public CraftingContainer getCraftSlots() {
      return this.craftSlots;
   }

   @Override
   public RecipeBookType getRecipeBookType() {
      return RecipeBookType.CRAFTING;
   }

   @Override
   protected Player owner() {
      return this.owner;
   }
}
```

#### 配套 `net.minecraft.world.inventory.ArmorSlot`（package-private，InventoryMenu 实际使用）

```java
package net.minecraft.world.inventory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;

class ArmorSlot extends Slot {
   private final LivingEntity owner;
   private final EquipmentSlot slot;
   @Nullable
   private final Identifier emptyIcon;

   public ArmorSlot(Container container, LivingEntity livingEntity, EquipmentSlot equipmentSlot, int i, int j, int k, @Nullable Identifier identifier) {
      super(container, i, j, k);
      this.owner = livingEntity;
      this.slot = equipmentSlot;
      this.emptyIcon = identifier;
   }

   @Override
   public void setByPlayer(ItemStack itemStack, ItemStack itemStack2) {
      this.owner.onEquipItem(this.slot, itemStack2, itemStack);
      super.setByPlayer(itemStack, itemStack2);
   }

   @Override
   public int getMaxStackSize() {
      return 1;
   }

   @Override
   public boolean mayPlace(ItemStack itemStack) {
      return this.owner.isEquippableInSlot(itemStack, this.slot);
   }

   @Override
   public boolean isActive() {
      return this.owner.canUseSlot(this.slot);
   }

   @Override
   public boolean mayPickup(Player player) {
      ItemStack itemStack = this.getItem();
      return !itemStack.isEmpty() && !player.isCreative() && EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)
         ? false
         : super.mayPickup(player);
   }

   @Nullable
   @Override
   public Identifier getNoItemIcon() {
      return this.emptyIcon;
   }
}
```

### 2.2 `InventoryScreen`：`renderBg` / `renderEntityInInventoryFollowsMouse` / `renderEntityInInventory`

1.21.11 **没有** `renderEntityInInventory(...)`。 3D 预览走 `renderEntityInInventoryFollowsMouse` → `GuiGraphics#submitEntityRenderState`。 预览黑框像素：`leftPos+26, topPos+8` 到 `leftPos+75, topPos+78`，scale 30。 blit：`guiGraphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, k, l, 0, 0, imageWidth, imageHeight, 256, 256)`。

下面贴 `InventoryScreen` 全文（含上述方法完整方法体，以及 `extractRenderState`）。

```java
package net.minecraft.client.gui.screens.inventory;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class InventoryScreen extends AbstractRecipeBookScreen<InventoryMenu> {
   private float xMouse;
   private float yMouse;
   private boolean buttonClicked;
   private final EffectsInInventory effects;

   public InventoryScreen(Player player) {
      super(player.inventoryMenu, new CraftingRecipeBookComponent(player.inventoryMenu), player.getInventory(), Component.translatable("container.crafting"));
      this.titleLabelX = 97;
      this.effects = new EffectsInInventory(this);
   }

   @Override
   public void containerTick() {
      super.containerTick();
      if (this.minecraft.player.hasInfiniteMaterials()) {
         this.minecraft
            .setScreen(
               new CreativeModeInventoryScreen(
                  this.minecraft.player, this.minecraft.player.connection.enabledFeatures(), this.minecraft.options.operatorItemsTab().get()
               )
            );
      }
   }

   @Override
   protected void init() {
      if (this.minecraft.player.hasInfiniteMaterials()) {
         this.minecraft
            .setScreen(
               new CreativeModeInventoryScreen(
                  this.minecraft.player, this.minecraft.player.connection.enabledFeatures(), this.minecraft.options.operatorItemsTab().get()
               )
            );
      } else {
         super.init();
      }
   }

   @Override
   protected ScreenPosition getRecipeBookButtonPosition() {
      return new ScreenPosition(this.leftPos + 104, this.height / 2 - 22);
   }

   @Override
   protected void onRecipeBookButtonClick() {
      this.buttonClicked = true;
   }

   @Override
   protected void renderLabels(GuiGraphics guiGraphics, int i, int j) {
      guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -12566464, false);
   }

   @Override
   public void render(GuiGraphics guiGraphics, int i, int j, float f) {
      this.effects.render(guiGraphics, i, j);
      super.render(guiGraphics, i, j, f);
      this.xMouse = i;
      this.yMouse = j;
   }

   @Override
   public boolean showsActiveEffects() {
      return this.effects.canSeeEffects();
   }

   @Override
   protected boolean isBiggerResultSlot() {
      return false;
   }

   @Override
   protected void renderBg(GuiGraphics guiGraphics, float f, int i, int j) {
      int k = this.leftPos;
      int l = this.topPos;
      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, k, l, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
      renderEntityInInventoryFollowsMouse(guiGraphics, k + 26, l + 8, k + 75, l + 78, 30, 0.0625F, this.xMouse, this.yMouse, this.minecraft.player);
   }

   public static void renderEntityInInventoryFollowsMouse(
      GuiGraphics guiGraphics, int i, int j, int k, int l, int m, float f, float g, float h, LivingEntity livingEntity
   ) {
      float n = (i + k) / 2.0F;
      float o = (j + l) / 2.0F;
      float p = (float)Math.atan((n - g) / 40.0F);
      float q = (float)Math.atan((o - h) / 40.0F);
      Quaternionf quaternionf = new Quaternionf().rotateZ((float) Math.PI);
      Quaternionf quaternionf2 = new Quaternionf().rotateX(q * 20.0F * (float) (Math.PI / 180.0));
      quaternionf.mul(quaternionf2);
      EntityRenderState entityRenderState = extractRenderState(livingEntity);
      if (entityRenderState instanceof LivingEntityRenderState livingEntityRenderState) {
         livingEntityRenderState.bodyRot = 180.0F + p * 20.0F;
         livingEntityRenderState.yRot = p * 20.0F;
         if (livingEntityRenderState.pose != Pose.FALL_FLYING) {
            livingEntityRenderState.xRot = -q * 20.0F;
         } else {
            livingEntityRenderState.xRot = 0.0F;
         }

         livingEntityRenderState.boundingBoxWidth = livingEntityRenderState.boundingBoxWidth / livingEntityRenderState.scale;
         livingEntityRenderState.boundingBoxHeight = livingEntityRenderState.boundingBoxHeight / livingEntityRenderState.scale;
         livingEntityRenderState.scale = 1.0F;
      }

      Vector3f vector3f = new Vector3f(0.0F, entityRenderState.boundingBoxHeight / 2.0F + f, 0.0F);
      guiGraphics.submitEntityRenderState(entityRenderState, m, vector3f, quaternionf, quaternionf2, i, j, k, l);
   }

   private static EntityRenderState extractRenderState(LivingEntity livingEntity) {
      EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
      EntityRenderer<? super LivingEntity, ?> entityRenderer = entityRenderDispatcher.getRenderer(livingEntity);
      EntityRenderState entityRenderState = entityRenderer.createRenderState(livingEntity, 1.0F);
      entityRenderState.lightCoords = 15728880;
      entityRenderState.shadowPieces.clear();
      entityRenderState.outlineColor = 0;
      return entityRenderState;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
      if (this.buttonClicked) {
         this.buttonClicked = false;
         return true;
      } else {
         return super.mouseReleased(mouseButtonEvent);
      }
   }
}
```

### 2.3 `AbstractContainerScreen` 构造、核心字段、`render` / `renderBg` / `renderLabels`

```java
// ---- class header, fields, constructor  (lines 32-85) ----
@Environment(EnvType.CLIENT)
public abstract class AbstractContainerScreen<T extends AbstractContainerMenu> extends Screen implements MenuAccess<T> {
   public static final Identifier INVENTORY_LOCATION = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
   private static final Identifier SLOT_HIGHLIGHT_BACK_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_back");
   private static final Identifier SLOT_HIGHLIGHT_FRONT_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_front");
   protected static final int BACKGROUND_TEXTURE_WIDTH = 256;
   protected static final int BACKGROUND_TEXTURE_HEIGHT = 256;
   private static final float SNAPBACK_SPEED = 100.0F;
   private static final int QUICKDROP_DELAY = 500;
   protected int imageWidth = 176;
   protected int imageHeight = 166;
   protected int titleLabelX;
   protected int titleLabelY;
   protected int inventoryLabelX;
   protected int inventoryLabelY;
   private final List<ItemSlotMouseAction> itemSlotMouseActions;
   protected final T menu;
   protected final Component playerInventoryTitle;
   @Nullable
   protected Slot hoveredSlot;
   @Nullable
   private Slot clickedSlot;
   @Nullable
   private Slot quickdropSlot;
   @Nullable
   private Slot lastClickSlot;
   @Nullable
   private AbstractContainerScreen.SnapbackData snapbackData;
   protected int leftPos;
   protected int topPos;
   private boolean isSplittingStack;
   private ItemStack draggingItem = ItemStack.EMPTY;
   private long quickdropTime;
   protected final Set<Slot> quickCraftSlots = Sets.newHashSet();
   protected boolean isQuickCrafting;
   private int quickCraftingType;
   @MouseButton
   private int quickCraftingButton;
   private boolean skipNextRelease;
   private int quickCraftingRemainder;
   private boolean doubleclick;
   private ItemStack lastQuickMoved = ItemStack.EMPTY;

   public AbstractContainerScreen(T abstractContainerMenu, Inventory inventory, Component component) {
      super(component);
      this.menu = abstractContainerMenu;
      this.playerInventoryTitle = inventory.getDisplayName();
      this.skipNextRelease = true;
      this.titleLabelX = 8;
      this.titleLabelY = 6;
      this.inventoryLabelX = 8;
      this.inventoryLabelY = this.imageHeight - 94;
      this.itemSlotMouseActions = new ArrayList<>();
   }

// ---- render  (lines 99-104) ----
   @Override
   public void render(GuiGraphics guiGraphics, int i, int j, float f) {
      this.renderContents(guiGraphics, i, j, f);
      this.renderCarriedItem(guiGraphics, i, j);
      this.renderSnapbackItem(guiGraphics);
   }

// ---- renderBackground -> renderBg  (lines 169-172) ----
   public void renderBackground(GuiGraphics guiGraphics, int i, int j, float f) {
      super.renderBackground(guiGraphics, i, j, f);
      this.renderBg(guiGraphics, f, i, j);
   }

// ---- renderLabels + abstract renderBg  (lines 228-233) ----
   protected void renderLabels(GuiGraphics guiGraphics, int i, int j) {
      guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -12566464, false);
      guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -12566464, false);
   }

   protected abstract void renderBg(GuiGraphics guiGraphics, float f, int i, int j);

// ---- empty-slot blitSprite via Slot.getNoItemIcon  (lines 267-273) ----
      if (itemStack.isEmpty() && slot.isActive()) {
         Identifier identifier = slot.getNoItemIcon();
         if (identifier != null) {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, identifier, k, l, 16, 16);
            bl2 = true;
         }
      }
```

---

## 三、1.21.11 GUI 3D 渲染管线（PictureInPictureRenderer）

### `net.minecraft.client.gui.render.pip.PictureInPictureRenderer`

```java
package net.minecraft.client.gui.render.pip;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.jspecify.annotations.Nullable;

@Environment(EnvType.CLIENT)
public abstract class PictureInPictureRenderer<T extends PictureInPictureRenderState> implements AutoCloseable {
   protected final BufferSource bufferSource;
   @Nullable
   private GpuTexture texture;
   @Nullable
   private GpuTextureView textureView;
   @Nullable
   private GpuTexture depthTexture;
   @Nullable
   private GpuTextureView depthTextureView;
   private final CachedOrthoProjectionMatrixBuffer projectionMatrixBuffer = new CachedOrthoProjectionMatrixBuffer(
      "PIP - " + this.getClass().getSimpleName(), -1000.0F, 1000.0F, true
   );

   protected PictureInPictureRenderer(BufferSource bufferSource) {
      this.bufferSource = bufferSource;
   }

   public void prepare(T pictureInPictureRenderState, GuiRenderState guiRenderState, int i) {
      int j = (pictureInPictureRenderState.x1() - pictureInPictureRenderState.x0()) * i;
      int k = (pictureInPictureRenderState.y1() - pictureInPictureRenderState.y0()) * i;
      boolean bl = this.texture == null || this.texture.getWidth(0) != j || this.texture.getHeight(0) != k;
      if (!bl && this.textureIsReadyToBlit(pictureInPictureRenderState)) {
         this.blitTexture(pictureInPictureRenderState, guiRenderState);
      } else {
         this.prepareTexturesAndProjection(bl, j, k);
         RenderSystem.outputColorTextureOverride = this.textureView;
         RenderSystem.outputDepthTextureOverride = this.depthTextureView;
         PoseStack poseStack = new PoseStack();
         poseStack.translate(j / 2.0F, this.getTranslateY(k, i), 0.0F);
         float f = i * pictureInPictureRenderState.scale();
         poseStack.scale(f, f, -f);
         this.renderToTexture(pictureInPictureRenderState, poseStack);
         this.bufferSource.endBatch();
         RenderSystem.outputColorTextureOverride = null;
         RenderSystem.outputDepthTextureOverride = null;
         this.blitTexture(pictureInPictureRenderState, guiRenderState);
      }
   }

   protected void blitTexture(T pictureInPictureRenderState, GuiRenderState guiRenderState) {
      guiRenderState.submitBlitToCurrentLayer(
         new BlitRenderState(
            RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
            TextureSetup.singleTexture(this.textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)),
            pictureInPictureRenderState.pose(),
            pictureInPictureRenderState.x0(),
            pictureInPictureRenderState.y0(),
            pictureInPictureRenderState.x1(),
            pictureInPictureRenderState.y1(),
            0.0F,
            1.0F,
            1.0F,
            0.0F,
            -1,
            pictureInPictureRenderState.scissorArea(),
            null
         )
      );
   }

   private void prepareTexturesAndProjection(boolean bl, int i, int j) {
      if (this.texture != null && bl) {
         this.texture.close();
         this.texture = null;
         this.textureView.close();
         this.textureView = null;
         this.depthTexture.close();
         this.depthTexture = null;
         this.depthTextureView.close();
         this.depthTextureView = null;
      }

      GpuDevice gpuDevice = RenderSystem.getDevice();
      if (this.texture == null) {
         this.texture = gpuDevice.createTexture(() -> "UI " + this.getTextureLabel() + " texture", 12, TextureFormat.RGBA8, i, j, 1, 1);
         this.textureView = gpuDevice.createTextureView(this.texture);
         this.depthTexture = gpuDevice.createTexture(() -> "UI " + this.getTextureLabel() + " depth texture", 8, TextureFormat.DEPTH32, i, j, 1, 1);
         this.depthTextureView = gpuDevice.createTextureView(this.depthTexture);
      }

      gpuDevice.createCommandEncoder().clearColorAndDepthTextures(this.texture, 0, this.depthTexture, 1.0);
      RenderSystem.setProjectionMatrix(this.projectionMatrixBuffer.getBuffer(i, j), ProjectionType.ORTHOGRAPHIC);
   }

   protected boolean textureIsReadyToBlit(T pictureInPictureRenderState) {
      return false;
   }

   protected float getTranslateY(int i, int j) {
      return i;
   }

   @Override
   public void close() {
      if (this.texture != null) {
         this.texture.close();
      }

      if (this.textureView != null) {
         this.textureView.close();
      }

      if (this.depthTexture != null) {
         this.depthTexture.close();
      }

      if (this.depthTextureView != null) {
         this.depthTextureView.close();
      }

      this.projectionMatrixBuffer.close();
   }

   public abstract Class<T> getRenderStateClass();

   protected abstract void renderToTexture(T pictureInPictureRenderState, PoseStack poseStack);

   protected abstract String getTextureLabel();
}
```

### `net.minecraft.client.gui.render.pip.GuiEntityRenderer`

```java
package net.minecraft.client.gui.render.pip;

import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.state.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class GuiEntityRenderer extends PictureInPictureRenderer<GuiEntityRenderState> {
   private final EntityRenderDispatcher entityRenderDispatcher;

   public GuiEntityRenderer(BufferSource bufferSource, EntityRenderDispatcher entityRenderDispatcher) {
      super(bufferSource);
      this.entityRenderDispatcher = entityRenderDispatcher;
   }

   @Override
   public Class<GuiEntityRenderState> getRenderStateClass() {
      return GuiEntityRenderState.class;
   }

   protected void renderToTexture(GuiEntityRenderState guiEntityRenderState, PoseStack poseStack) {
      Minecraft.getInstance().gameRenderer.getLighting().setupFor(Entry.ENTITY_IN_UI);
      Vector3f vector3f = guiEntityRenderState.translation();
      poseStack.translate(vector3f.x, vector3f.y, vector3f.z);
      poseStack.mulPose(guiEntityRenderState.rotation());
      Quaternionf quaternionf = guiEntityRenderState.overrideCameraAngle();
      FeatureRenderDispatcher featureRenderDispatcher = Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher();
      CameraRenderState cameraRenderState = new CameraRenderState();
      if (quaternionf != null) {
         cameraRenderState.orientation = quaternionf.conjugate(new Quaternionf()).rotateY((float) Math.PI);
      }

      this.entityRenderDispatcher
         .submit(guiEntityRenderState.renderState(), cameraRenderState, 0.0, 0.0, 0.0, poseStack, featureRenderDispatcher.getSubmitNodeStorage());
      featureRenderDispatcher.renderAllFeatures();
   }

   @Override
   protected float getTranslateY(int i, int j) {
      return i / 2.0F;
   }

   @Override
   protected String getTextureLabel() {
      return "entity";
   }
}
```

### `net.minecraft.client.gui.render.state.pip.GuiEntityRenderState`

```java
package net.minecraft.client.gui.render.state.pip;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

@Environment(EnvType.CLIENT)
public record GuiEntityRenderState(
   EntityRenderState renderState,
   Vector3f translation,
   Quaternionf rotation,
   @Nullable Quaternionf overrideCameraAngle,
   int x0,
   int y0,
   int x1,
   int y1,
   float scale,
   @Nullable ScreenRectangle scissorArea,
   @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
   public GuiEntityRenderState(
      EntityRenderState entityRenderState,
      Vector3f vector3f,
      Quaternionf quaternionf,
      @Nullable Quaternionf quaternionf2,
      int i,
      int j,
      int k,
      int l,
      float f,
      @Nullable ScreenRectangle screenRectangle
   ) {
      this(
         entityRenderState,
         vector3f,
         quaternionf,
         quaternionf2,
         i,
         j,
         k,
         l,
         f,
         screenRectangle,
         PictureInPictureRenderState.getBounds(i, j, k, l, screenRectangle)
      );
   }
}
```

### `net.minecraft.client.gui.render.pip.GuiSkinRenderer`

```java
package net.minecraft.client.gui.render.pip;

import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.state.pip.GuiSkinRenderState;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4fStack;

@Environment(EnvType.CLIENT)
public class GuiSkinRenderer extends PictureInPictureRenderer<GuiSkinRenderState> {
   public GuiSkinRenderer(BufferSource bufferSource) {
      super(bufferSource);
   }

   @Override
   public Class<GuiSkinRenderState> getRenderStateClass() {
      return GuiSkinRenderState.class;
   }

   protected void renderToTexture(GuiSkinRenderState guiSkinRenderState, PoseStack poseStack) {
      Minecraft.getInstance().gameRenderer.getLighting().setupFor(Entry.PLAYER_SKIN);
      int i = Minecraft.getInstance().getWindow().getGuiScale();
      Matrix4fStack matrix4fStack = RenderSystem.getModelViewStack();
      matrix4fStack.pushMatrix();
      float f = guiSkinRenderState.scale() * i;
      matrix4fStack.rotateAround(Axis.XP.rotationDegrees(guiSkinRenderState.rotationX()), 0.0F, f * -guiSkinRenderState.pivotY(), 0.0F);
      poseStack.mulPose(Axis.YP.rotationDegrees(-guiSkinRenderState.rotationY()));
      poseStack.translate(0.0F, -1.6010001F, 0.0F);
      RenderType renderType = guiSkinRenderState.playerModel().renderType(guiSkinRenderState.texture());
      guiSkinRenderState.playerModel().renderToBuffer(poseStack, this.bufferSource.getBuffer(renderType), 15728880, OverlayTexture.NO_OVERLAY);
      this.bufferSource.endBatch();
      matrix4fStack.popMatrix();
   }

   @Override
   protected String getTextureLabel() {
      return "player skin";
   }
}
```

### `net.minecraft.client.gui.render.state.pip.GuiSkinRenderState`

```java
package net.minecraft.client.gui.render.state.pip;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

@Environment(EnvType.CLIENT)
public record GuiSkinRenderState(
   PlayerModel playerModel,
   Identifier texture,
   float rotationX,
   float rotationY,
   float pivotY,
   int x0,
   int y0,
   int x1,
   int y1,
   float scale,
   @Nullable ScreenRectangle scissorArea,
   @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
   public GuiSkinRenderState(
      PlayerModel playerModel, Identifier identifier, float f, float g, float h, int i, int j, int k, int l, float m, @Nullable ScreenRectangle screenRectangle
   ) {
      this(playerModel, identifier, f, g, h, i, j, k, l, m, screenRectangle, PictureInPictureRenderState.getBounds(i, j, k, l, screenRectangle));
   }
}
```

### 3.4 `GuiGraphics` 与 PictureInPicture / Entity / Skin / blit / blitSprite

`RenderPipelines.GUI_TEXTURED` 在 **`net.minecraft.client.renderer.RenderPipelines`**（不是 `net.minecraft.client.gui.render.RenderPipelines`）。

`GuiGraphics` **没有** 通用 `submitPicturesInPictureState`。 自定义 PiP 走 `guiGraphics.guiRenderState.submitPicturesInPictureState(...)`（`SpecialGuiElementRegistry` 注释里的 `DrawContext#state`）。 原版实体/皮肤预览走 `submitEntityRenderState` / `submitSkinRenderState`，内部再提交 PiP。

javap 签名：

```
Compiled from "GuiGraphics.java"
public class net.minecraft.client.gui.GuiGraphics {
  public final net.minecraft.client.gui.GuiGraphics$ScissorStack scissorStack;
  public final net.minecraft.client.gui.render.state.GuiRenderState guiRenderState;
  public net.minecraft.client.gui.GuiGraphics(net.minecraft.client.Minecraft, net.minecraft.client.gui.render.state.GuiRenderState, int, int);
  public void requestCursor(com.mojang.blaze3d.platform.cursor.CursorType);
  public void applyCursor(com.mojang.blaze3d.platform.Window);
  public int guiWidth();
  public int guiHeight();
  public void nextStratum();
  public void blurBeforeThisStratum();
  public org.joml.Matrix3x2fStack pose();
  public void hLine(int, int, int, int);
  public void vLine(int, int, int, int);
  public void enableScissor(int, int, int, int);
  public void disableScissor();
  public boolean containsPointInScissor(int, int);
  public void fill(int, int, int, int, int);
  public void fill(com.mojang.blaze3d.pipeline.RenderPipeline, int, int, int, int, int);
  public void fillGradient(int, int, int, int, int, int);
  public void fill(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.client.gui.render.TextureSetup, int, int, int, int);
  public void textHighlight(int, int, int, int, boolean);
  public void drawCenteredString(net.minecraft.client.gui.Font, java.lang.String, int, int, int);
  public void drawCenteredString(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int);
  public void drawCenteredString(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int);
  public void drawString(net.minecraft.client.gui.Font, java.lang.String, int, int, int);
  public void drawString(net.minecraft.client.gui.Font, java.lang.String, int, int, int, boolean);
  public void drawString(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int);
  public void drawString(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int, boolean);
  public void drawString(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int);
  public void drawString(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int, boolean);
  public void drawWordWrap(net.minecraft.client.gui.Font, net.minecraft.network.chat.FormattedText, int, int, int, int);
  public void drawWordWrap(net.minecraft.client.gui.Font, net.minecraft.network.chat.FormattedText, int, int, int, int, boolean);
  public void drawStringWithBackdrop(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int, int);
  public void renderOutline(int, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, int, int, float);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, int, int, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, int, int, int, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.client.renderer.texture.TextureAtlasSprite, int, int, int, int);
  public void blitSprite(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.client.renderer.texture.TextureAtlasSprite, int, int, int, int, int);
  public void blit(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int);
  public void blit(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int);
  public void blit(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int, int);
  public void blit(com.mojang.blaze3d.pipeline.RenderPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int, int, int);
  public void blit(net.minecraft.resources.Identifier, int, int, int, int, float, float, float, float);
  public void renderItem(net.minecraft.world.item.ItemStack, int, int);
  public void renderItem(net.minecraft.world.item.ItemStack, int, int, int);
  public void renderFakeItem(net.minecraft.world.item.ItemStack, int, int);
  public void renderFakeItem(net.minecraft.world.item.ItemStack, int, int, int);
  public void renderItem(net.minecraft.world.entity.LivingEntity, net.minecraft.world.item.ItemStack, int, int, int);
  public void renderItemDecorations(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int);
  public void renderItemDecorations(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int, java.lang.String);
  public void setTooltipForNextFrame(net.minecraft.network.chat.Component, int, int);
  public void setTooltipForNextFrame(java.util.List<net.minecraft.util.FormattedCharSequence>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, net.minecraft.resources.Identifier);
  public void setComponentTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, int, int);
  public void setComponentTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<? extends net.minecraft.util.FormattedCharSequence>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<? extends net.minecraft.util.FormattedCharSequence>, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.util.FormattedCharSequence>, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, int, int, boolean);
  public void renderTooltip(net.minecraft.client.gui.Font, java.util.List<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent>, int, int, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, net.minecraft.resources.Identifier);
  public void renderDeferredElements();
  public void renderComponentHoverEffect(net.minecraft.client.gui.Font, net.minecraft.network.chat.Style, int, int);
  public void submitMapRenderState(net.minecraft.client.renderer.state.MapRenderState);
  public void submitEntityRenderState(net.minecraft.client.renderer.entity.state.EntityRenderState, float, org.joml.Vector3f, org.joml.Quaternionf, org.joml.Quaternionf, int, int, int, int);
  public void submitSkinRenderState(net.minecraft.client.model.player.PlayerModel, net.minecraft.resources.Identifier, float, float, float, float, int, int, int, int);
  public void submitBookModelRenderState(net.minecraft.client.model.object.book.BookModel, net.minecraft.resources.Identifier, float, float, float, int, int, int, int);
  public void submitBannerPatternRenderState(net.minecraft.client.model.object.banner.BannerFlagModel, net.minecraft.world.item.DyeColor, net.minecraft.world.level.block.entity.BannerPatternLayers, int, int, int, int);
  public void submitSignRenderState(net.minecraft.client.model.Model$Simple, float, net.minecraft.world.level.block.state.properties.WoodType, int, int, int, int);
  public void submitProfilerChartRenderState(java.util.List<net.minecraft.util.profiling.ResultField>, int, int, int, int);
  public net.minecraft.client.renderer.texture.TextureAtlasSprite getSprite(net.minecraft.client.resources.model.Material);
  public net.minecraft.client.gui.ActiveTextCollector textRendererForWidget(net.minecraft.client.gui.components.AbstractWidget, net.minecraft.client.gui.GuiGraphics$HoveredTextEffects);
  public net.minecraft.client.gui.ActiveTextCollector textRenderer();
  public net.minecraft.client.gui.ActiveTextCollector textRenderer(net.minecraft.client.gui.GuiGraphics$HoveredTextEffects);
  public net.minecraft.client.gui.ActiveTextCollector textRenderer(net.minecraft.client.gui.GuiGraphics$HoveredTextEffects, java.util.function.Consumer<net.minecraft.network.chat.Style>);
}
```

`GuiRenderState`（PiP 入口）：

```
Compiled from "GuiRenderState.java"
public class net.minecraft.client.gui.render.state.GuiRenderState {
  public net.minecraft.client.gui.render.state.GuiRenderState();
  public void nextStratum();
  public void blurBeforeThisStratum();
  public void up();
  public void submitItem(net.minecraft.client.gui.render.state.GuiItemRenderState);
  public void submitText(net.minecraft.client.gui.render.state.GuiTextRenderState);
  public void submitPicturesInPictureState(net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState);
  public void submitGuiElement(net.minecraft.client.gui.render.state.GuiElementRenderState);
  public void submitBlitToCurrentLayer(net.minecraft.client.gui.render.state.BlitRenderState);
  public void submitGlyphToCurrentLayer(net.minecraft.client.gui.render.state.GuiElementRenderState);
  public java.util.Set<java.lang.Object> getItemModelIdentities();
  public void forEachElement(java.util.function.Consumer<net.minecraft.client.gui.render.state.GuiElementRenderState>, net.minecraft.client.gui.render.state.GuiRenderState$TraverseRange);
  public void forEachItem(java.util.function.Consumer<net.minecraft.client.gui.render.state.GuiItemRenderState>);
  public void forEachText(java.util.function.Consumer<net.minecraft.client.gui.render.state.GuiTextRenderState>);
  public void forEachPictureInPicture(java.util.function.Consumer<net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState>);
  public void sortElements(java.util.Comparator<net.minecraft.client.gui.render.state.GuiElementRenderState>);
  public void reset();
}
```

`RenderPipelines` 常量：

```
class net.minecraft.client.renderer.RenderPipelines
  public static final com.mojang.blaze3d.pipeline.RenderPipeline$Snippet GUI_TEXTURED_SNIPPET;
  public static final com.mojang.blaze3d.pipeline.RenderPipeline GUI_TEXTURED;
  public static final com.mojang.blaze3d.pipeline.RenderPipeline GUI_TEXTURED_PREMULTIPLIED_ALPHA;
```

对应方法体（Vineflower）：

```java
// ---- public blitSprite overloads  (lines 307-390) ----
   public void blitSprite(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l) {
      this.blitSprite(renderPipeline, identifier, i, j, k, l, -1);
   }

   public void blitSprite(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l, float f) {
      this.blitSprite(renderPipeline, identifier, i, j, k, l, ARGB.white(f));
   }

   private static GuiSpriteScaling getSpriteScaling(TextureAtlasSprite textureAtlasSprite) {
      return textureAtlasSprite.contents().<GuiMetadataSection>getAdditionalMetadata(GuiMetadataSection.TYPE).orElse(GuiMetadataSection.DEFAULT).scaling();
   }

   public void blitSprite(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l, int m) {
      TextureAtlasSprite textureAtlasSprite = this.guiSprites.getSprite(identifier);
      GuiSpriteScaling guiSpriteScaling = getSpriteScaling(textureAtlasSprite);
      switch (guiSpriteScaling) {
         case Stretch stretch:
            this.blitSprite(renderPipeline, textureAtlasSprite, i, j, k, l, m);
            break;
         case Tile tile:
            this.blitTiledSprite(renderPipeline, textureAtlasSprite, i, j, k, l, 0, 0, tile.width(), tile.height(), tile.width(), tile.height(), m);
            break;
         case NineSlice nineSlice:
            this.blitNineSlicedSprite(renderPipeline, textureAtlasSprite, nineSlice, i, j, k, l, m);
            break;
         default:
      }
   }

   public void blitSprite(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l, int m, int n, int o, int p) {
      this.blitSprite(renderPipeline, identifier, i, j, k, l, m, n, o, p, -1);
   }

   public void blitSprite(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l, int m, int n, int o, int p, int q) {
      TextureAtlasSprite textureAtlasSprite = this.guiSprites.getSprite(identifier);
      GuiSpriteScaling guiSpriteScaling = getSpriteScaling(textureAtlasSprite);
      if (guiSpriteScaling instanceof Stretch) {
         this.blitSprite(renderPipeline, textureAtlasSprite, i, j, k, l, m, n, o, p, q);
      } else {
         this.enableScissor(m, n, m + o, n + p);
         this.blitSprite(renderPipeline, identifier, m - k, n - l, i, j, q);
         this.disableScissor();
      }
   }

   public void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite textureAtlasSprite, int i, int j, int k, int l) {
      this.blitSprite(renderPipeline, textureAtlasSprite, i, j, k, l, -1);
   }

   public void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite textureAtlasSprite, int i, int j, int k, int l, int m) {
      if (k != 0 && l != 0) {
         this.innerBlit(
            renderPipeline,
            textureAtlasSprite.atlasLocation(),
            i,
            i + k,
            j,
            j + l,
            textureAtlasSprite.getU0(),
            textureAtlasSprite.getU1(),
            textureAtlasSprite.getV0(),
            textureAtlasSprite.getV1(),
            m
         );
      }
   }

   private void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite textureAtlasSprite, int i, int j, int k, int l, int m, int n, int o, int p, int q) {
      if (o != 0 && p != 0) {
         this.innerBlit(
            renderPipeline,
            textureAtlasSprite.atlasLocation(),
            m,
            m + o,
            n,
            n + p,
            textureAtlasSprite.getU((float)k / i),
            textureAtlasSprite.getU((float)(k + o) / i),
            textureAtlasSprite.getV((float)l / j),
            textureAtlasSprite.getV((float)(l + p) / j),
            q
         );
      }
   }

// ---- public blit overloads + innerBlit  (lines 593-616) ----
   public void blit(RenderPipeline renderPipeline, Identifier identifier, int i, int j, float f, float g, int k, int l, int m, int n, int o) {
      this.blit(renderPipeline, identifier, i, j, f, g, k, l, k, l, m, n, o);
   }

   public void blit(RenderPipeline renderPipeline, Identifier identifier, int i, int j, float f, float g, int k, int l, int m, int n) {
      this.blit(renderPipeline, identifier, i, j, f, g, k, l, k, l, m, n);
   }

   public void blit(RenderPipeline renderPipeline, Identifier identifier, int i, int j, float f, float g, int k, int l, int m, int n, int o, int p) {
      this.blit(renderPipeline, identifier, i, j, f, g, k, l, m, n, o, p, -1);
   }

   public void blit(RenderPipeline renderPipeline, Identifier identifier, int i, int j, float f, float g, int k, int l, int m, int n, int o, int p, int q) {
      this.innerBlit(renderPipeline, identifier, i, i + k, j, j + l, (f + 0.0F) / o, (f + m) / o, (g + 0.0F) / p, (g + n) / p, q);
   }

   public void blit(Identifier identifier, int i, int j, int k, int l, float f, float g, float h, float m) {
      this.innerBlit(RenderPipelines.GUI_TEXTURED, identifier, i, k, j, l, f, g, h, m, -1);
   }

   private void innerBlit(RenderPipeline renderPipeline, Identifier identifier, int i, int j, int k, int l, float f, float g, float h, float m, int n) {
      AbstractTexture abstractTexture = this.minecraft.getTextureManager().getTexture(identifier);
      this.submitBlit(renderPipeline, abstractTexture.getTextureView(), abstractTexture.getSampler(), i, k, j, l, f, g, h, m, n);
   }

// ---- submitEntityRenderState + submitSkinRenderState  (lines 1018-1029) ----
   public void submitEntityRenderState(
      EntityRenderState entityRenderState, float f, Vector3f vector3f, Quaternionf quaternionf, @Nullable Quaternionf quaternionf2, int i, int j, int k, int l
   ) {
      this.guiRenderState
         .submitPicturesInPictureState(
            new GuiEntityRenderState(entityRenderState, vector3f, quaternionf, quaternionf2, i, j, k, l, f, this.scissorStack.peek())
         );
   }

   public void submitSkinRenderState(PlayerModel playerModel, Identifier identifier, float f, float g, float h, float i, int j, int k, int l, int m) {
      this.guiRenderState.submitPicturesInPictureState(new GuiSkinRenderState(playerModel, identifier, g, h, i, j, k, l, m, f, this.scissorStack.peek()));
   }
```

### `net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry (Fabric API 0.141.6+1.21.11 / fabric-rendering-v1 16.2.10，Loom Mojmap remapped sources)`

```java
/*
 * Copyright (c) 2016, 2017, 2018, 2019 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.fabricmc.fabric.api.client.rendering.v1;

import java.util.Objects;

import org.jetbrains.annotations.ApiStatus;
import net.fabricmc.fabric.impl.client.rendering.SpecialGuiElementRegistryImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * Allows registering {@linkplain PictureInPictureRenderer special gui element renderers},
 * used to render custom gui elements beyond the methods available in {@link net.minecraft.client.gui.GuiGraphics DrawContext}.
 *
 * <p>To render a custom gui element, first implement and register a {@link PictureInPictureRenderer}.
 * When you want to render, add an instance of the corresponding render state to {@link net.minecraft.client.gui.GuiGraphics#field_59826 DrawContext#state} using {@link net.minecraft.client.gui.render.state.GuiRenderState#submitPicturesInPictureState(net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState)}  GuiRenderState#addSpecialElement(SpecialGuiElementRenderState)}.
 */
public final class SpecialGuiElementRegistry {
	/**
	 * Registers a new {@link Factory} used to create a new {@link PictureInPictureRenderer} instance.
	 */
	public static void register(Factory factory) {
		Objects.requireNonNull(factory, "factory");
		SpecialGuiElementRegistryImpl.register(factory);
	}

	/**
	 * A factory to create a new {@link PictureInPictureRenderer} instance.
	 */
	@FunctionalInterface
	public interface Factory {
		PictureInPictureRenderer<?> createSpecialRenderer(Context ctx);
	}

	@ApiStatus.NonExtendable
	public interface Context {
		/**
		 * @return the {@link MultiBufferSource.BufferSource}.
		 */
		MultiBufferSource.BufferSource vertexConsumers();

		/**
		 * @return the {@link Minecraft} instance.
		 */
		Minecraft client();

		/**
		 * @return the {@link SubmitNodeCollector} instance.
		 */
		SubmitNodeCollector orderedRenderCommandQueue();
	}
}
```

---

## 四、Fabric ScreenHandler 注册与空槽贴图

### `net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType`

```java
/*
 * Copyright (c) 2016, 2017, 2018, 2019 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.fabricmc.fabric.api.screenhandler.v1;

import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * A {@link MenuType} for an extended screen handler that
 * synchronizes additional data to the client when it is opened.
 *
 * <p>Extended screen handlers can be opened using
 * {@link net.minecraft.world.entity.player.Player#openMenu(MenuProvider)
 * PlayerEntity.openHandledScreen} with an
 * {@link ExtendedScreenHandlerFactory}.
 *
 * <h2>Example</h2>
 * <pre>
 * {@code
 * // Data class
 * public record OvenData(String label) {
 *     public static final PacketCodec<RegistryByteBuf, OvenData> PACKET_CODEC = PacketCodec.tuple(
 *     	PacketCodecs.STRING,
 *     	OvenData::label,
 *     	OvenData::new
 *     );
 * }
 *
 * // Creating and registering the type
 * public static final ExtendedScreenHandlerType<OvenScreenHandler> OVEN =
 * 	new ExtendedScreenHandlerType((syncId, inventory, data) -> ..., OvenData.PACKET_CODEC);
 * Registry.register(Registry.MENU, Identifier.fromNamespaceAndPath("modid", "custom_menu"), OVEN);
 *
 * // Note: remember to also register the screen using vanilla's MenuScreens!
 *
 * // Screen handler class
 * public class OvenScreenHandler extends AbstractContainerMenu {
 * 	public OvenScreenHandler(int syncId) {
 * 		super(MyScreenHandlers.OVEN, syncId);
 * 	}
 * }
 *
 * // Opening the extended screen handler
 * var factory = new ExtendedScreenHandlerFactory() {
 * 	...
 * };
 * player.openHandlerScreen(factory); // only works on ServerPlayerEntity instances
 * }
 * </pre>
 *
 * @param <T> the type of screen handler created by this type
 * @param <D> the type of the data
 */
public class ExtendedScreenHandlerType<T extends AbstractContainerMenu, D> extends MenuType<T> {
	private final ExtendedFactory<T, D> factory;
	private final StreamCodec<? super RegistryFriendlyByteBuf, D> packetCodec;

	/**
	 * Constructs an extended screen handler type.
	 *
	 * @param factory the screen handler factory used for {@link #create(int, Inventory, Object)}
	 */
	public ExtendedScreenHandlerType(ExtendedFactory<T, D> factory, StreamCodec<? super RegistryFriendlyByteBuf, D> packetCodec) {
		super(null, FeatureFlags.VANILLA_SET);
		this.factory = Objects.requireNonNull(factory, "screen handler factory cannot be null");
		this.packetCodec = Objects.requireNonNull(packetCodec, "packet codec cannot be null");
	}

	/**
	 * @throws UnsupportedOperationException always; use {@link #create(int, Inventory, Object)}
	 * @deprecated Use {@link #create(int, Inventory, Object)} instead.
	 */
	@Deprecated
	@Override
	public final T create(int syncId, Inventory inventory) {
		throw new UnsupportedOperationException("Use ExtendedScreenHandlerType.create(int, PlayerInventory, PacketByteBuf)!");
	}

	/**
	 * Creates a new screen handler using the extra opening data.
	 *
	 * @param syncId    the sync ID
	 * @param inventory the player inventory
	 * @param data      the synced opening data
	 * @return the created screen handler
	 */
	public T create(int syncId, Inventory inventory, D data) {
		return factory.create(syncId, inventory, data);
	}

	/**
	 * @return the packet codec for serializing the data of this screen handler
	 */
	public StreamCodec<? super RegistryFriendlyByteBuf, D> getPacketCodec() {
		return packetCodec;
	}

	/**
	 * A factory for creating screen handler instances from
	 * additional opening data.
	 * This is primarily used on the client, but can be called on the
	 * server too.
	 *
	 * @param <T> the type of screen handlers created
	 * @param <D> the type of the data
	 * @see #create(int, Inventory, Object)
	 */
	@FunctionalInterface
	public interface ExtendedFactory<T extends AbstractContainerMenu, D> {
		/**
		 * Creates a new screen handler with additional screen opening data.
		 *
		 * @param syncId    the synchronization ID
		 * @param inventory the player inventory
		 * @param data      the synced data
		 * @return the created screen handler
		 */
		T create(int syncId, Inventory inventory, D data);
	}
}
```

### `net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory`

```java
/*
 * Copyright (c) 2016, 2017, 2018, 2019 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.fabricmc.fabric.api.screenhandler.v1;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;

/**
 * An extension of {@code NamedScreenHandlerFactory} that can write additional data to a screen opening packet.
 * This is used for {@linkplain ExtendedScreenHandlerType extended screen handlers}.
 *
 * @see ExtendedScreenHandlerType usage examples
 */
public interface ExtendedScreenHandlerFactory<D> extends MenuProvider {
	/**
	 * Writes additional server -&gt; client screen opening data to the buffer.
	 *
	 * @param player the player that is opening the screen
	 * @return the screen opening data
	 */
	D getScreenOpeningData(ServerPlayer player);
}
```

BlockPos 作为打开数据时用 `BlockPos.STREAM_CODEC`：

```
public static final StreamCodec<ByteBuf, BlockPos> STREAM_CODEC;
```

注册例：`new ExtendedScreenHandlerType<>(PlayerStatueMenu::new, BlockPos.STREAM_CODEC)`， 再 `Registry.register(BuiltInRegistries.MENU, id, type)`。 服务端 `player.openMenu(factory)`，factory 实现 `ExtendedScreenHandlerFactory<BlockPos>`， `getScreenOpeningData(ServerPlayer)` 返回 `be.getBlockPos()`。

### 4.2 `MenuScreens#register`

```java
// ---- register  (lines 57-64) ----
   public static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
      MenuType<? extends M> menuType, MenuScreens.ScreenConstructor<M, U> screenConstructor
   ) {
      MenuScreens.ScreenConstructor<?, ?> screenConstructor2 = SCREENS.put(menuType, screenConstructor);
      if (screenConstructor2 != null) {
         throw new IllegalStateException("Duplicate registration for " + BuiltInRegistries.MENU.getKey(menuType));
      }
   }

// ---- ScreenConstructor  (lines 107-116) ----
   @Environment(EnvType.CLIENT)
   public interface ScreenConstructor<T extends AbstractContainerMenu, U extends Screen & MenuAccess<T>> {
      default void fromPacket(Component component, MenuType<T> menuType, Minecraft minecraft, int i) {
         U screen = this.create((T)menuType.create(i, minecraft.player.getInventory()), minecraft.player.getInventory(), component);
         minecraft.player.containerMenu = screen.getMenu();
         minecraft.setScreen(screen);
      }

      U create(T abstractContainerMenu, Inventory inventory, Component component);
   }
```

签名：
`public static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(`
`    MenuType<? extends M> menuType, MenuScreens.ScreenConstructor<M, U> screenConstructor)`

### 4.3 原版 `assets/minecraft/textures/gui/sprites/container/slot/`（1.21.11 clientOnly jar）

存在，含盔甲与武器空槽精灵。Identifier 形式为 `minecraft:container/slot/<name>`（见 `InventoryMenu.EMPTY_ARMOR_SLOT_*`）。

清单：

- `helmet.png`（盔甲头）
- `chestplate.png`（盔甲胸）
- `leggings.png`（盔甲腿）
- `boots.png`（盔甲脚）
- `shield.png`（副手/盾）
- `sword.png`（剑，主手空槽可用）
- `axe.png`
- `pickaxe.png`
- `shovel.png`
- `hoe.png`
- `spear.png`
- `dye.png`
- `emerald.png`
- `diamond.png`
- `banner.png`
- `banner_pattern.png`
- `saddle.png`
- `horse_armor.png`
- `llama_armor.png`
- `nautilus_armor.png`
- `nautilus_armor_inventory.png`
- `potion.png`
- `brewing_fuel.png`
- `redstone_dust.png`
- `lapis_lazuli.png`
- `quartz.png`
- `amethyst_shard.png`
- `ingot.png`
- `smithing_template_netherite_upgrade.png`
- `smithing_template_armor_trim.png`
