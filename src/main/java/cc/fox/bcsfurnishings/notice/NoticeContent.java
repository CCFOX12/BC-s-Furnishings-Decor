package cc.fox.bcsfurnishings.notice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;
import org.jspecify.annotations.Nullable;

public record NoticeContent(String title, String body, boolean sealed, String author, int generation)
		implements TooltipProvider {
	public static final int MAX_TITLE = 32;
	public static final int MAX_BODY = 1024;
	public static final int MAX_AUTHOR = 32;
	public static final int MAX_GENERATION = 2;
	public static final int SEALED_STACK_SIZE = 16;

	public static final Codec<NoticeContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("title", "").forGetter(NoticeContent::title),
			Codec.STRING.optionalFieldOf("body", "").forGetter(NoticeContent::body),
			Codec.BOOL.optionalFieldOf("sealed", false).forGetter(NoticeContent::sealed),
			Codec.STRING.optionalFieldOf("author", "").forGetter(NoticeContent::author),
			ExtraCodecs.intRange(0, MAX_GENERATION).optionalFieldOf("generation", 0).forGetter(NoticeContent::generation)
	).apply(instance, NoticeContent::new));

	public static final StreamCodec<ByteBuf, NoticeContent> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(MAX_TITLE),
			NoticeContent::title,
			ByteBufCodecs.stringUtf8(MAX_BODY),
			NoticeContent::body,
			ByteBufCodecs.BOOL,
			NoticeContent::sealed,
			ByteBufCodecs.stringUtf8(MAX_AUTHOR),
			NoticeContent::author,
			ByteBufCodecs.VAR_INT,
			NoticeContent::generation,
			NoticeContent::new
	);

	public NoticeContent {
		title = sanitize(title, MAX_TITLE, true);
		body = sanitize(body, MAX_BODY, false);
		author = sanitize(author, MAX_AUTHOR, true);
		generation = Mth.clamp(generation, 0, MAX_GENERATION);
	}

	public boolean hasText() {
		return !this.title.isEmpty() || !this.body.isEmpty();
	}

	@Override
	public void addToTooltip(Item.TooltipContext context, Consumer<Component> tooltip, TooltipFlag flag, DataComponentGetter components) {
		if (!this.sealed) {
			return;
		}
		tooltip.accept(Component.translatable("tooltip.bcs_furnishings.notice_paper.author", this.author)
				.withStyle(ChatFormatting.GRAY));
		tooltip.accept(Component.translatable("tooltip.bcs_furnishings.notice_paper.generation." + this.generation)
				.withStyle(ChatFormatting.GRAY));
		tooltip.accept(Component.translatable("block.bcs_furnishings.notice_paper").withStyle(ChatFormatting.GRAY));
	}

	public boolean canClone() {
		return this.sealed && this.generation < MAX_GENERATION;
	}

	public NoticeContent nextGeneration() {
		return new NoticeContent(this.title, this.body, true, this.author, this.generation + 1);
	}

	public static NoticeContent draft(String title, String body) {
		return new NoticeContent(title, body, false, "", 0);
	}

	public static NoticeContent sealed(String title, String body, String author) {
		return new NoticeContent(title, body, true, author, 0);
	}

	public static @Nullable NoticeContent of(ItemStack stack) {
		return stack.get(NoticeComponents.CONTENT);
	}

	public static boolean isSealed(ItemStack stack) {
		NoticeContent content = of(stack);
		return content != null && content.sealed();
	}

	public static boolean isBlank(ItemStack stack) {
		if (!stack.is(NoticeBlocks.ITEM)) {
			return false;
		}
		NoticeContent content = of(stack);
		return content == null || (!content.sealed() && !content.hasText());
	}

	public static void applyDraft(ItemStack stack, String title, String body) {
		stack.set(NoticeComponents.CONTENT, draft(title, body));
		stack.remove(DataComponents.MAX_STACK_SIZE);
		stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		stack.remove(DataComponents.ITEM_NAME);
	}

	public static void applySealed(ItemStack stack, NoticeContent content) {
		stack.set(NoticeComponents.CONTENT, content);
		stack.set(DataComponents.MAX_STACK_SIZE, SEALED_STACK_SIZE);
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		if (content.title().isEmpty()) {
			stack.remove(DataComponents.ITEM_NAME);
		} else {
			stack.set(DataComponents.ITEM_NAME, Component.literal(content.title()));
		}
	}

	public static void clear(ItemStack stack) {
		stack.remove(NoticeComponents.CONTENT);
		stack.remove(DataComponents.MAX_STACK_SIZE);
		stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		stack.remove(DataComponents.ITEM_NAME);
	}

	public static String sanitize(String value, int max, boolean singleLine) {
		if (value == null || value.isEmpty()) {
			return "";
		}
		String text = value.replace('\u00A7', ' ');
		if (singleLine) {
			text = text.replace('\r', ' ').replace('\n', ' ');
		} else {
			text = text.replace('\r', '\n');
		}
		if (text.length() > max) {
			return text.substring(0, max);
		}
		return text;
	}
}
