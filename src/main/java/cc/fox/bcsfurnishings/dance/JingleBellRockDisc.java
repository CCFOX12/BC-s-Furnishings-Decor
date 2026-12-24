package cc.fox.bcsfurnishings.dance;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.head.BallHeads;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;

public final class JingleBellRockDisc {
	public static final ResourceKey<JukeboxSong> SONG_KEY = ResourceKey.create(
			Registries.JUKEBOX_SONG, BcsFurnishings.id("jingle_bell_rock"));
	public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(
			Registries.ITEM, BcsFurnishings.id("music_disc_jingle_bell_rock"));
	public static SoundEvent SOUND;
	public static Item ITEM;
	public static Item AULD_LANG_SYNE;
	public static Item SILENT_NIGHT;
	public static Item ALL_I_WANT_FOR_CHRISTMAS;
	public static Item SANTA_TELL_ME;
	public static Item WE_WISH_YOU_A_MERRY_CHRISTMAS;
	public static Item LAST_CHRISTMAS;
	public static Item STARS_AND_STRIPES_FOREVER;
	private static final List<Item> ITEMS = new ArrayList<>();

	private JingleBellRockDisc() {
	}

	public static List<Item> items() {
		return Collections.unmodifiableList(ITEMS);
	}

	public static void register() {
		ITEM = registerDisc("jingle_bell_rock");
		AULD_LANG_SYNE = registerDisc("auld_lang_syne");
		SILENT_NIGHT = registerDisc("silent_night");
		ALL_I_WANT_FOR_CHRISTMAS = registerDisc("all_i_want_for_christmas_is_you");
		SANTA_TELL_ME = registerDisc("santa_tell_me");
		WE_WISH_YOU_A_MERRY_CHRISTMAS = registerDisc("we_wish_you_a_merry_christmas");
		LAST_CHRISTMAS = registerDisc("last_christmas");
		STARS_AND_STRIPES_FOREVER = registerDisc("stars_and_stripes_forever");
	}

	private static Item registerDisc(String songPath) {
		ResourceKey<JukeboxSong> songKey = ResourceKey.create(Registries.JUKEBOX_SONG, BcsFurnishings.id(songPath));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("music_disc_" + songPath));
		SoundEvent sound = Registry.register(
				BuiltInRegistries.SOUND_EVENT,
				BcsFurnishings.id("music_disc." + songPath),
				SoundEvent.createVariableRangeEvent(BcsFurnishings.id("music_disc." + songPath)));
		if (SOUND == null) {
			SOUND = sound;
		}
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey, new Item(new Item.Properties()
				.setId(itemKey)
				.stacksTo(1)
				.rarity(Rarity.RARE)
				.jukeboxPlayable(songKey)));
		ItemGroupEvents.modifyEntriesEvent(BallHeads.TAB_KEY).register(entries -> entries.accept(item));
		ITEMS.add(item);
		return item;
	}
}
