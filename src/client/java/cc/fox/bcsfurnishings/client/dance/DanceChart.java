package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.dance.style.DanceStyle;
import cc.fox.bcsfurnishings.client.dance.style.DanceStyles;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

public final class DanceChart {
	private final String defaultStyleId;
	private final double bpm;
	private final double firstBeatOffsetSec;
	private final int beatsPerBar;
	private final int downbeatOffset;
	private final double[] beats;
	private final double[] barEnergy;
	private final Section[] sections;
	private final int[] cumulativeSlots;
	private final int tailAdvance;

	public record Section(int startBar, int endBar, String label, String styleId) {
	}

	private DanceChart(
			String defaultStyleId,
			double bpm,
			double firstBeatOffsetSec,
			int beatsPerBar,
			int downbeatOffset,
			double[] beats,
			double[] barEnergy,
			Section[] sections,
			int[] cumulativeSlots,
			int tailAdvance
	) {
		this.defaultStyleId = defaultStyleId;
		this.bpm = bpm;
		this.firstBeatOffsetSec = firstBeatOffsetSec;
		this.beatsPerBar = beatsPerBar;
		this.downbeatOffset = downbeatOffset;
		this.beats = beats;
		this.barEnergy = barEnergy;
		this.sections = sections;
		this.cumulativeSlots = cumulativeSlots;
		this.tailAdvance = tailAdvance;
	}

	public static @Nullable DanceChart parse(JsonObject json) {
		double bpm = json.has("bpm") ? json.get("bpm").getAsDouble() : 0.0;
		if (!(bpm > 0.0) || Double.isNaN(bpm) || Double.isInfinite(bpm)) {
			return null;
		}
		int beatsPerBar = json.has("beats_per_bar") ? json.get("beats_per_bar").getAsInt() : 4;
		if (beatsPerBar < 2) {
			return null;
		}
		double firstBeatOffsetSec = json.has("first_beat_offset_sec") ? json.get("first_beat_offset_sec").getAsDouble() : 0.0;
		int downbeatOffset = json.has("downbeat_offset") ? json.get("downbeat_offset").getAsInt() : 0;
		String defaultStyleId = json.has("default_style")
				? json.get("default_style").getAsString()
				: (json.has("style") ? json.get("style").getAsString() : DanceStyles.CAMPFIRE_RING);
		double[] beats = readStrictBeats(json.get("beats"));
		if (json.has("beats") && json.get("beats").isJsonArray() && json.getAsJsonArray("beats").size() > 0 && beats.length == 0) {
			return null;
		}
		double[] barEnergy = readEnergy(json.get("bar_energy"));
		Section[] sections = readSections(json.get("sections"));
		int barCount = Math.max(1, barEnergy.length);
		for (Section section : sections) {
			barCount = Math.max(barCount, section.endBar);
		}
		if (beats.length > 0) {
			barCount = Math.max(barCount, (int) Math.ceil(beats.length / (double) beatsPerBar));
		}
		int[] cumulative = new int[barCount + 1];
		cumulative[0] = 0;
		DanceChart chart = new DanceChart(
				defaultStyleId, bpm, firstBeatOffsetSec, beatsPerBar, downbeatOffset,
				beats, barEnergy, sections, cumulative, 0
		);
		int lastAdvance = DanceStyles.get(defaultStyleId).slotAdvancePerBar();
		for (int b = 0; b < barCount; b++) {
			int advance = chart.styleAtBar(b).slotAdvancePerBar();
			cumulative[b + 1] = cumulative[b] + advance;
			lastAdvance = advance;
		}
		return new DanceChart(
				defaultStyleId, bpm, firstBeatOffsetSec, beatsPerBar, downbeatOffset,
				beats, barEnergy, sections, cumulative, lastAdvance
		);
	}

	public int beatsPerBar() {
		return beatsPerBar;
	}

	public double durationHintSec() {
		if (this.beats.length > 0) {
			return this.beats[this.beats.length - 1] + 60.0 / this.bpm + DanceMotionProfile.SONG_END_PADDING_SEC;
		}
		return 600.0;
	}

	public double beatAt(double elapsedSec) {
		double raw;
		if (beats.length == 0) {
			raw = (elapsedSec - firstBeatOffsetSec) * bpm / 60.0;
		} else if (elapsedSec < beats[0]) {
			double dt = beats.length > 1 ? beats[1] - beats[0] : 60.0 / bpm;
			raw = (elapsedSec - beats[0]) / dt;
		} else if (elapsedSec > beats[beats.length - 1]) {
			double last = beats[beats.length - 1];
			double dt = 60.0 / bpm;
			raw = (beats.length - 1) + (elapsedSec - last) / dt;
		} else {
			int hi = beats.length - 1;
			int lo = 0;
			while (lo + 1 < hi) {
				int mid = (lo + hi) >>> 1;
				if (beats[mid] <= elapsedSec) {
					lo = mid;
				} else {
					hi = mid;
				}
			}
			double span = beats[hi] - beats[lo];
			double u = span <= 0.0 ? 0.0 : (elapsedSec - beats[lo]) / span;
			raw = lo + u;
		}
		return raw - downbeatOffset;
	}

	public double smoothEnergy(double barPos) {
		if (barEnergy.length == 0) {
			return 1.0;
		}
		double max = barEnergy.length - 1;
		if (barPos < 0.0) {
			barPos = 0.0;
		} else if (barPos > max) {
			barPos = max;
		}
		int i = (int) Math.floor(barPos);
		if (i >= barEnergy.length - 1) {
			return barEnergy[barEnergy.length - 1];
		}
		double u = barPos - i;
		return DanceMotionProfile.lerp(barEnergy[i], barEnergy[i + 1], u);
	}

	public String styleIdAtBar(int barIndex) {
		for (Section section : sections) {
			if (barIndex >= section.startBar && barIndex < section.endBar) {
				return section.styleId;
			}
		}
		return defaultStyleId;
	}

	public DanceStyle styleAtBar(int barIndex) {
		return DanceStyles.get(styleIdAtBar(barIndex));
	}

	public int cumulativeSlotAtBar(int barIndex) {
		if (barIndex < 0) {
			return 0;
		}
		if (barIndex < cumulativeSlots.length) {
			return cumulativeSlots[barIndex];
		}
		int lastIndex = cumulativeSlots.length - 1;
		int extra = barIndex - lastIndex;
		return cumulativeSlots[lastIndex] + extra * tailAdvance;
	}

	private static double[] readStrictBeats(@Nullable JsonElement element) {
		if (element == null || !element.isJsonArray()) {
			return new double[0];
		}
		JsonArray array = element.getAsJsonArray();
		List<Double> kept = new ArrayList<>(array.size());
		double last = Double.NEGATIVE_INFINITY;
		for (JsonElement item : array) {
			double value = item.getAsDouble();
			if (Double.isNaN(value) || Double.isInfinite(value)) {
				continue;
			}
			if (value > last) {
				kept.add(value);
				last = value;
			}
		}
		double[] out = new double[kept.size()];
		for (int i = 0; i < kept.size(); i++) {
			out[i] = kept.get(i);
		}
		return out;
	}

	private static double[] readEnergy(@Nullable JsonElement element) {
		if (element == null || !element.isJsonArray()) {
			return new double[0];
		}
		JsonArray array = element.getAsJsonArray();
		double[] out = new double[array.size()];
		for (int i = 0; i < array.size(); i++) {
			out[i] = DanceMotionProfile.clamp01(array.get(i).getAsDouble());
		}
		return out;
	}

	private static Section[] readSections(@Nullable JsonElement element) {
		if (element == null || !element.isJsonArray()) {
			return new Section[0];
		}
		JsonArray array = element.getAsJsonArray();
		List<Section> list = new ArrayList<>(array.size());
		for (JsonElement item : array) {
			if (!item.isJsonObject()) {
				continue;
			}
			JsonObject obj = item.getAsJsonObject();
			int start = obj.has("start_bar") ? obj.get("start_bar").getAsInt() : 0;
			int end = obj.has("end_bar") ? obj.get("end_bar").getAsInt() : start;
			if (end <= start) {
				continue;
			}
			String label = obj.has("label") ? obj.get("label").getAsString() : "";
			String style = obj.has("style") ? obj.get("style").getAsString() : DanceStyles.CAMPFIRE_RING;
			list.add(new Section(start, end, label, style));
		}
		return list.toArray(Section[]::new);
	}
}
