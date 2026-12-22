package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Giant-only hat mesh: inner 8³ GeckoLib-matched cube plus a non-overlapping
 * 10×9×10 voxel shell (thickness 0.45px). Cells never share a plane, so rim
 * Z-fighting is a topology problem rather than a depth-bias one.
 *
 * Overlay UV follows the in-game GeckoLib 5.4.5 mapping (U swapped when not
 * mirrored). Down hat is not extruded.
 */
public final class GiantBall3DMeshCache {
	private static final Map<Identifier, Optional<GiantBall3DMesh>> CACHE = new ConcurrentHashMap<>();
	private static final int TEX = 64;
	private static final int GX = 10;
	private static final int GY = 9;
	private static final int GZ = 10;
	private static final float D_PX = 0.45F;
	private static final float[] X_EDGES = {
			-4.0F - D_PX, -4.0F, -3.0F, -2.0F, -1.0F, 0.0F, 1.0F, 2.0F, 3.0F, 4.0F, 4.0F + D_PX
	};
	private static final float[] Z_EDGES = {
			-4.0F - D_PX, -4.0F, -3.0F, -2.0F, -1.0F, 0.0F, 1.0F, 2.0F, 3.0F, 4.0F, 4.0F + D_PX
	};
	private static final float[] Y_EDGES = {
			0.01F, 1.0F, 2.0F, 3.0F, 4.0F, 5.0F, 6.0F, 7.0F, 8.0F, 8.0F + D_PX
	};
	private static final float INNER = 4.0F / 16.0F;
	private static final float INNER_TOP = 8.0F / 16.0F;
	private static final float INNER_BOTTOM = 0.005F / 16.0F;

	private GiantBall3DMeshCache() {
	}

	public static void clear() {
		CACHE.clear();
	}

	public static @Nullable GiantBall3DMesh get(Identifier textureId) {
		return CACHE.computeIfAbsent(textureId, GiantBall3DMeshCache::bake).orElse(null);
	}

	private static Optional<GiantBall3DMesh> bake(Identifier textureId) {
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(textureId);
		if (resource.isEmpty()) {
			return Optional.empty();
		}
		try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
			if (image.getWidth() != TEX || image.getHeight() != TEX) {
				return Optional.empty();
			}
			List<Quad> opaque = new ArrayList<>();
			List<Quad> translucent = new ArrayList<>();
			addInnerCube(opaque);
			VoxelCell[][][] grid = newGrid();
			fillMainShell(grid, image);
			fillVerticalEdges(grid);
			fillTopEdges(grid);
			fillTopCorners(grid);
			emitShell(grid, opaque, translucent);
			return Optional.of(new GiantBall3DMesh(List.copyOf(opaque), List.copyOf(translucent)));
		} catch (Exception exception) {
			BcsFurnishings.LOGGER.warn("Failed to bake giant ball 3D mesh for {}", textureId, exception);
			return Optional.empty();
		}
	}

	private static VoxelCell[][][] newGrid() {
		VoxelCell[][][] grid = new VoxelCell[GX][GY][GZ];
		for (int x = 0; x < GX; x++) {
			for (int y = 0; y < GY; y++) {
				for (int z = 0; z < GZ; z++) {
					grid[x][y][z] = new VoxelCell();
				}
			}
		}
		return grid;
	}

	private static boolean isInnerCore(int gx, int gy, int gz) {
		return gx >= 1 && gx <= 8 && gy >= 0 && gy <= 7 && gz >= 1 && gz <= 8;
	}

	private static boolean inBounds(int gx, int gy, int gz) {
		return gx >= 0 && gx < GX && gy >= 0 && gy < GY && gz >= 0 && gz < GZ;
	}

	/**
	 * Overlay 8×8 faces, 1:1 with the inner head after GeckoLib U-swap.
	 * North/south/east/west/up only; down hat is not placed on the grid.
	 */
	private static void fillMainShell(VoxelCell[][][] grid, NativeImage image) {
		for (int gy = 0; gy < 8; gy++) {
			int py = 7 - gy;
			for (int gx = 1; gx <= 8; gx++) {
				int px = 8 - gx;
				occupyMain(grid[gx][gy][0], image, 40 + px, 8 + py, Dir.NEG_Z);
				occupyMain(grid[gx][gy][9], image, 56 + px, 8 + py, Dir.POS_Z);
			}
			for (int gz = 1; gz <= 8; gz++) {
				occupyMain(grid[9][gy][gz], image, 32 + (8 - gz), 8 + py, Dir.POS_X);
				occupyMain(grid[0][gy][gz], image, 48 + (gz - 1), 8 + py, Dir.NEG_X);
			}
		}
		for (int gx = 1; gx <= 8; gx++) {
			int px = 8 - gx;
			for (int gz = 1; gz <= 8; gz++) {
				int pz = 8 - gz;
				occupyMain(grid[gx][8][gz], image, 40 + px, pz, Dir.POS_Y);
			}
		}
	}

	private static void occupyMain(VoxelCell cell, NativeImage image, int u, int v, Dir main) {
		int alpha = alpha(image, u, v);
		if (alpha < 8) {
			return;
		}
		cell.occupied = true;
		cell.translucent = alpha < 250;
		cell.hasSrc = true;
		cell.srcU = u;
		cell.srcV = v;
		for (Dir dir : Dir.values()) {
			cell.set(dir, u, v, dir == main);
		}
	}

	private static void fillVerticalEdges(VoxelCell[][][] grid) {
		for (int gy = 0; gy < 8; gy++) {
			fillVertEdge(grid, 0, gy, 0, 1, gy, 0, 0, gy, 1, Dir.NEG_Z, Dir.NEG_X);
			fillVertEdge(grid, 9, gy, 0, 8, gy, 0, 9, gy, 1, Dir.NEG_Z, Dir.POS_X);
			fillVertEdge(grid, 0, gy, 9, 1, gy, 9, 0, gy, 8, Dir.POS_Z, Dir.NEG_X);
			fillVertEdge(grid, 9, gy, 9, 8, gy, 9, 9, gy, 8, Dir.POS_Z, Dir.POS_X);
		}
	}

	private static void fillVertEdge(
			VoxelCell[][][] grid,
			int gx, int gy, int gz,
			int ax, int ay, int az,
			int bx, int by, int bz,
			Dir zOut, Dir xOut) {
		VoxelCell cellA = grid[ax][ay][az];
		VoxelCell cellB = grid[bx][by][bz];
		if (!cellA.occupied || !cellB.occupied) {
			return;
		}
		VoxelCell cell = grid[gx][gy][gz];
		cell.occupied = true;
		cell.translucent = cellA.translucent && cellB.translucent;
		VoxelCell cap = preferOpaque(cellA, cellB);
		copySrc(cell, cap);
		copyInset(cell, zOut, cellA);
		copyInset(cell, xOut, cellB);
		copyInset(cell, Dir.POS_Y, cap);
		copyInset(cell, Dir.NEG_Y, cap);
	}

	private static void fillTopEdges(VoxelCell[][][] grid) {
		for (int gx = 1; gx <= 8; gx++) {
			fillTopEdge(grid, gx, 8, 0, gx, 7, 0, gx, 8, 1, Dir.NEG_Z);
			fillTopEdge(grid, gx, 8, 9, gx, 7, 9, gx, 8, 8, Dir.POS_Z);
		}
		for (int gz = 1; gz <= 8; gz++) {
			fillTopEdge(grid, 0, 8, gz, 0, 7, gz, 1, 8, gz, Dir.NEG_X);
			fillTopEdge(grid, 9, 8, gz, 9, 7, gz, 8, 8, gz, Dir.POS_X);
		}
	}

	private static void fillTopEdge(
			VoxelCell[][][] grid,
			int gx, int gy, int gz,
			int sx, int sy, int sz,
			int tx, int ty, int tz,
			Dir sideOut) {
		VoxelCell side = grid[sx][sy][sz];
		VoxelCell top = grid[tx][ty][tz];
		if (!side.occupied || !top.occupied) {
			return;
		}
		VoxelCell cell = grid[gx][gy][gz];
		cell.occupied = true;
		cell.translucent = side.translucent && top.translucent;
		VoxelCell cap = preferOpaque(side, top);
		copySrc(cell, cap);
		copyInset(cell, sideOut, side);
		copyInset(cell, Dir.POS_Y, top);
		for (Dir dir : Dir.values()) {
			if (dir != sideOut && dir != Dir.POS_Y && !cell.hasUv[dir.ordinal()]) {
				copyInset(cell, dir, cap);
			}
		}
	}

	private static void fillTopCorners(VoxelCell[][][] grid) {
		fillTopCorner(grid, 0, 8, 0,
				new int[] {0, 7, 0}, new int[] {1, 8, 0}, new int[] {0, 8, 1},
				Dir.NEG_X, 0, 7, 1,
				Dir.NEG_Z, 1, 7, 0,
				Dir.POS_Y, 1, 8, 1);
		fillTopCorner(grid, 9, 8, 0,
				new int[] {9, 7, 0}, new int[] {8, 8, 0}, new int[] {9, 8, 1},
				Dir.POS_X, 9, 7, 1,
				Dir.NEG_Z, 8, 7, 0,
				Dir.POS_Y, 8, 8, 1);
		fillTopCorner(grid, 0, 8, 9,
				new int[] {0, 7, 9}, new int[] {1, 8, 9}, new int[] {0, 8, 8},
				Dir.NEG_X, 0, 7, 8,
				Dir.POS_Z, 1, 7, 9,
				Dir.POS_Y, 1, 8, 8);
		fillTopCorner(grid, 9, 8, 9,
				new int[] {9, 7, 9}, new int[] {8, 8, 9}, new int[] {9, 8, 8},
				Dir.POS_X, 9, 7, 8,
				Dir.POS_Z, 8, 7, 9,
				Dir.POS_Y, 8, 8, 8);
	}

	private static void fillTopCorner(
			VoxelCell[][][] grid, int gx, int gy, int gz,
			int[] e0, int[] e1, int[] e2,
			Dir d0, int m0x, int m0y, int m0z,
			Dir d1, int m1x, int m1y, int m1z,
			Dir d2, int m2x, int m2y, int m2z) {
		VoxelCell[] edges = {grid[e0[0]][e0[1]][e0[2]], grid[e1[0]][e1[1]][e1[2]], grid[e2[0]][e2[1]][e2[2]]};
		int occupied = 0;
		boolean allTranslucent = true;
		VoxelCell first = null;
		for (VoxelCell edge : edges) {
			if (!edge.occupied) {
				continue;
			}
			occupied++;
			allTranslucent &= edge.translucent;
			if (first == null) {
				first = edge;
			}
		}
		if (occupied < 2) {
			return;
		}
		VoxelCell cell = grid[gx][gy][gz];
		cell.occupied = true;
		cell.translucent = allTranslucent;
		if (first != null) {
			copySrc(cell, first);
		}
		assignCornerDir(cell, d0, grid, m0x, m0y, m0z, edges);
		assignCornerDir(cell, d1, grid, m1x, m1y, m1z, edges);
		assignCornerDir(cell, d2, grid, m2x, m2y, m2z, edges);
	}

	private static void assignCornerDir(
			VoxelCell dest, Dir dir, VoxelCell[][][] grid,
			int mx, int my, int mz, VoxelCell[] fallbacks) {
		if (inBounds(mx, my, mz) && grid[mx][my][mz].occupied && grid[mx][my][mz].hasSrc) {
			copyInset(dest, dir, grid[mx][my][mz]);
			return;
		}
		for (VoxelCell fallback : fallbacks) {
			if (fallback.occupied && fallback.hasSrc) {
				copyInset(dest, dir, fallback);
				return;
			}
		}
	}

	private static void emitShell(VoxelCell[][][] grid, List<Quad> opaque, List<Quad> translucent) {
		for (int gx = 0; gx < GX; gx++) {
			for (int gy = 0; gy < GY; gy++) {
				for (int gz = 0; gz < GZ; gz++) {
					if (isInnerCore(gx, gy, gz)) {
						continue;
					}
					VoxelCell cell = grid[gx][gy][gz];
					if (!cell.occupied) {
						continue;
					}
					List<Quad> target = cell.translucent ? translucent : opaque;
					for (Dir dir : Dir.values()) {
						if (shouldEmit(grid, gx, gy, gz, dir, cell)) {
							target.add(faceQuad(gx, gy, gz, dir, cell));
						}
					}
				}
			}
		}
	}

	private static boolean shouldEmit(VoxelCell[][][] grid, int gx, int gy, int gz, Dir dir, VoxelCell cell) {
		int nx = gx + dir.dx;
		int ny = gy + dir.dy;
		int nz = gz + dir.dz;
		if (inBounds(nx, ny, nz) && isInnerCore(nx, ny, nz)) {
			return false;
		}
		if (inBounds(nx, ny, nz) && grid[nx][ny][nz].occupied) {
			if (cell.translucent) {
				return false;
			}
			return grid[nx][ny][nz].translucent;
		}
		return true;
	}

	private static Quad faceQuad(int gx, int gy, int gz, Dir dir, VoxelCell cell) {
		float x0 = X_EDGES[gx] / 16.0F;
		float x1 = X_EDGES[gx + 1] / 16.0F;
		float y0 = Y_EDGES[gy] / 16.0F;
		float y1 = Y_EDGES[gy + 1] / 16.0F;
		float z0 = Z_EDGES[gz] / 16.0F;
		float z1 = Z_EDGES[gz + 1] / 16.0F;
		float[] uv = cell.uv(dir);
		float u0 = uv[0];
		float v0 = uv[1];
		float u1 = uv[2];
		float v1 = uv[3];
		return switch (dir) {
			case NEG_X -> quad(
					x0, y1, z1, u1, v0,
					x0, y1, z0, u0, v0,
					x0, y0, z0, u0, v1,
					x0, y0, z1, u1, v1,
					-1.0F, 0.0F, 0.0F);
			case POS_X -> quad(
					x1, y1, z0, u1, v0,
					x1, y1, z1, u0, v0,
					x1, y0, z1, u0, v1,
					x1, y0, z0, u1, v1,
					1.0F, 0.0F, 0.0F);
			case NEG_Y -> quad(
					x0, y0, z0, u1, v1,
					x1, y0, z0, u0, v1,
					x1, y0, z1, u0, v0,
					x0, y0, z1, u1, v0,
					0.0F, -1.0F, 0.0F);
			case POS_Y -> quad(
					x0, y1, z1, u1, v0,
					x1, y1, z1, u0, v0,
					x1, y1, z0, u0, v1,
					x0, y1, z0, u1, v1,
					0.0F, 1.0F, 0.0F);
			case NEG_Z -> quad(
					x0, y1, z0, u1, v0,
					x1, y1, z0, u0, v0,
					x1, y0, z0, u0, v1,
					x0, y0, z0, u1, v1,
					0.0F, 0.0F, -1.0F);
			case POS_Z -> quad(
					x1, y1, z1, u1, v0,
					x0, y1, z1, u0, v0,
					x0, y0, z1, u0, v1,
					x1, y0, z1, u1, v1,
					0.0F, 0.0F, 1.0F);
		};
	}

	private static void addInnerCube(List<Quad> opaque) {
		float n = -INNER;
		float p = INNER;
		float t = INNER_TOP;
		float b = INNER_BOTTOM;
		opaque.add(quad(
				n, t, n, 16f / TEX, 8f / TEX,
				p, t, n, 8f / TEX, 8f / TEX,
				p, b, n, 8f / TEX, 16f / TEX,
				n, b, n, 16f / TEX, 16f / TEX,
				0.0F, 0.0F, -1.0F));
		opaque.add(quad(
				p, t, n, 8f / TEX, 8f / TEX,
				p, t, p, 0f / TEX, 8f / TEX,
				p, b, p, 0f / TEX, 16f / TEX,
				p, b, n, 8f / TEX, 16f / TEX,
				1.0F, 0.0F, 0.0F));
		opaque.add(quad(
				p, t, p, 32f / TEX, 8f / TEX,
				n, t, p, 24f / TEX, 8f / TEX,
				n, b, p, 24f / TEX, 16f / TEX,
				p, b, p, 32f / TEX, 16f / TEX,
				0.0F, 0.0F, 1.0F));
		opaque.add(quad(
				n, t, p, 24f / TEX, 8f / TEX,
				n, t, n, 16f / TEX, 8f / TEX,
				n, b, n, 16f / TEX, 16f / TEX,
				n, b, p, 24f / TEX, 16f / TEX,
				-1.0F, 0.0F, 0.0F));
		opaque.add(quad(
				n, t, p, 16f / TEX, 0f / TEX,
				p, t, p, 8f / TEX, 0f / TEX,
				p, t, n, 8f / TEX, 8f / TEX,
				n, t, n, 16f / TEX, 8f / TEX,
				0.0F, 1.0F, 0.0F));
		opaque.add(quad(
				n, b, n, 24f / TEX, 8f / TEX,
				p, b, n, 16f / TEX, 8f / TEX,
				p, b, p, 16f / TEX, 0f / TEX,
				n, b, p, 24f / TEX, 0f / TEX,
				0.0F, -1.0F, 0.0F));
	}

	private static int alpha(NativeImage image, int x, int y) {
		if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
			return 0;
		}
		return ARGB.alpha(image.getPixel(x, y));
	}

	private static float[] pixelUv(int u, int v, boolean inset) {
		float pad = inset ? 0.15F : 0.0F;
		return new float[] {
				(u + pad) / TEX,
				(v + pad) / TEX,
				(u + 1.0F - pad) / TEX,
				(v + 1.0F - pad) / TEX
		};
	}

	private static VoxelCell preferOpaque(VoxelCell a, VoxelCell b) {
		if (!a.translucent) {
			return a;
		}
		if (!b.translucent) {
			return b;
		}
		return a;
	}

	private static void copySrc(VoxelCell dest, VoxelCell src) {
		dest.hasSrc = src.hasSrc;
		dest.srcU = src.srcU;
		dest.srcV = src.srcV;
	}

	private static void copyInset(VoxelCell dest, Dir dir, VoxelCell src) {
		if (!src.hasSrc) {
			return;
		}
		dest.set(dir, src.srcU, src.srcV, false);
	}

	private static Quad quad(
			float x0, float y0, float z0, float u0, float v0,
			float x1, float y1, float z1, float u1, float v1,
			float x2, float y2, float z2, float u2, float v2,
			float x3, float y3, float z3, float u3, float v3,
			float nx, float ny, float nz) {
		return new Quad(new Vert[] {
				new Vert(x0, y0, z0, u0, v0),
				new Vert(x1, y1, z1, u1, v1),
				new Vert(x2, y2, z2, u2, v2),
				new Vert(x3, y3, z3, u3, v3)
		}, nx, ny, nz);
	}

	public record GiantBall3DMesh(List<Quad> opaqueQuads, List<Quad> translucentQuads) {
		public void submit(PoseStack.Pose pose, VertexConsumer consumer, int light, List<Quad> quads) {
			for (Quad quad : quads) {
				for (Vert vert : quad.verts()) {
					consumer.addVertex(pose, vert.x(), vert.y(), vert.z())
							.setColor(0xFFFFFFFF)
							.setUv(vert.u(), vert.v())
							.setOverlay(OverlayTexture.NO_OVERLAY)
							.setLight(light)
							.setNormal(pose, quad.nx(), quad.ny(), quad.nz());
				}
			}
		}
	}

	public record Quad(Vert[] verts, float nx, float ny, float nz) {
	}

	public record Vert(float x, float y, float z, float u, float v) {
	}

	private enum Dir {
		NEG_X(-1, 0, 0),
		POS_X(1, 0, 0),
		NEG_Y(0, -1, 0),
		POS_Y(0, 1, 0),
		NEG_Z(0, 0, -1),
		POS_Z(0, 0, 1);

		final int dx;
		final int dy;
		final int dz;

		Dir(int dx, int dy, int dz) {
			this.dx = dx;
			this.dy = dy;
			this.dz = dz;
		}
	}

	private static final class VoxelCell {
		boolean occupied;
		boolean translucent;
		boolean hasSrc;
		int srcU;
		int srcV;
		final int[] u = new int[6];
		final int[] v = new int[6];
		final boolean[] exact = new boolean[6];
		final boolean[] hasUv = new boolean[6];

		void set(Dir dir, int texU, int texV, boolean exactUv) {
			int i = dir.ordinal();
			this.u[i] = texU;
			this.v[i] = texV;
			this.exact[i] = exactUv;
			this.hasUv[i] = true;
		}

		float[] uv(Dir dir) {
			int i = dir.ordinal();
			if (this.hasUv[i]) {
				return pixelUv(this.u[i], this.v[i], !this.exact[i]);
			}
			for (int j = 0; j < 6; j++) {
				if (this.hasUv[j]) {
					return pixelUv(this.u[j], this.v[j], true);
				}
			}
			if (this.hasSrc) {
				return pixelUv(this.srcU, this.srcV, true);
			}
			return pixelUv(0, 0, true);
		}
	}
}
