package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jspecify.annotations.Nullable;

public final class DanceCharts {
	private static volatile Map<Identifier, DanceChart> CHARTS = Map.of();

	private DanceCharts() {
	}

	public static void registerReloadListener() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("dance_charts"),
				(ResourceManagerReloadListener) DanceCharts::reload
		);
	}

	public static @Nullable DanceChart get(Identifier songId) {
		return CHARTS.get(songId);
	}

	private static void reload(ResourceManager manager) {
		Map<Identifier, DanceChart> next = new HashMap<>();
		for (Map.Entry<Identifier, Resource> entry : manager.listResources("dance_chart", id -> id.getPath().endsWith(".json")).entrySet()) {
			Identifier fileId = entry.getKey();
			Identifier songId = songIdFromFile(fileId);
			if (songId == null) {
				BcsFurnishings.LOGGER.warn("Skipping dance chart with bad path {}", fileId);
				continue;
			}
			try (Reader reader = entry.getValue().openAsReader()) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				DanceChart chart = DanceChart.parse(json);
				if (chart == null) {
					BcsFurnishings.LOGGER.warn("Rejected dance chart {} (bpm/beats_per_bar/beats invalid)", fileId);
					continue;
				}
				next.put(songId, chart);
			} catch (Exception exception) {
				BcsFurnishings.LOGGER.warn("Failed to load dance chart {}", fileId, exception);
			}
		}
		CHARTS = Map.copyOf(next);
		DanceManager.onChartsReloaded();
	}

	private static @Nullable Identifier songIdFromFile(Identifier fileId) {
		String path = fileId.getPath();
		String prefix = "dance_chart/";
		if (!path.startsWith(prefix) || !path.endsWith(".json")) {
			return null;
		}
		String rel = path.substring(prefix.length(), path.length() - 5);
		int slash = rel.indexOf('/');
		if (slash <= 0 || slash >= rel.length() - 1) {
			return null;
		}
		return Identifier.fromNamespaceAndPath(rel.substring(0, slash), rel.substring(slash + 1));
	}
}
