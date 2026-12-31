import java.util.*;

/** Version-independent LOD core. Colors are ints, 0 = air. Arrays are indexed [x][y][z], y = up. */
public final class LodMesher {
    public enum Side { TOP, NORTH, SOUTH, WEST, EAST }
    public record Face(int x, int y, int z, int size, Side side, int color) {}

    /** Shrinks f*f*f blocks into one cube. More than half air = empty. */
    public static int[][][] downsample(int[][][] b, int f) {
        int sx = ceil(b.length, f), sy = ceil(b[0].length, f), sz = ceil(b[0][0].length, f);
        int[][][] out = new int[sx][sy][sz];
        for (int x = 0; x < sx; x++) for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) {
            Map<Integer, Integer> counts = new HashMap<>();
            int solid = 0;
            for (int i = x * f; i < Math.min(b.length, (x + 1) * f); i++)
                for (int j = y * f; j < Math.min(b[0].length, (y + 1) * f); j++)
                    for (int k = z * f; k < Math.min(b[0][0].length, (z + 1) * f); k++)
                        if (b[i][j][k] != 0) { solid++; counts.merge(b[i][j][k], 1, Integer::sum); }
            if (solid * 2 >= f * f * f)
                out[x][y][z] = Collections.max(counts.entrySet(), Map.Entry.comparingByValue()).getKey();
        }
        return out;
    }

    /** Builds top and side faces only, and skips caves sealed off from the sky. */
    public static List<Face> mesh(int[][][] c, int size) {
        int sx = c.length, sy = c[0].length, sz = c[0][0].length;
        boolean[][][] open = new boolean[sx][sy][sz];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int x = 0; x < sx; x++) for (int z = 0; z < sz; z++) visit(c, open, queue, x, sy - 1, z);
        // Air on the region edge counts as open, so cliffs at borders are not lost.
        for (int y = 0; y < sy; y++) for (int x = 0; x < sx; x++) for (int z = 0; z < sz; z++)
            if (x == 0 || z == 0 || x == sx - 1 || z == sz - 1) visit(c, open, queue, x, y, z);
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : dirs) visit(c, open, queue, p[0] + d[0], p[1] + d[1], p[2] + d[2]);
        }
        List<Face> faces = new ArrayList<>();
        for (int x = 0; x < sx; x++) for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) {
            int color = c[x][y][z];
            if (color == 0) continue;
            if (y == sy - 1 || open[x][y + 1][z]) faces.add(new Face(x, y, z, size, Side.TOP, color));
            if (z > 0 && open[x][y][z - 1]) faces.add(new Face(x, y, z, size, Side.NORTH, color));
            if (z < sz - 1 && open[x][y][z + 1]) faces.add(new Face(x, y, z, size, Side.SOUTH, color));
            if (x > 0 && open[x - 1][y][z]) faces.add(new Face(x, y, z, size, Side.WEST, color));
            if (x < sx - 1 && open[x + 1][y][z]) faces.add(new Face(x, y, z, size, Side.EAST, color));
        }
        return faces;
    }

    private static void visit(int[][][] c, boolean[][][] open, ArrayDeque<int[]> q, int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= c.length || y >= c[0].length || z >= c[0][0].length) return;
        if (c[x][y][z] != 0 || open[x][y][z]) return;
        open[x][y][z] = true;
        q.add(new int[]{x, y, z});
    }

    private static int ceil(int a, int b) { return (a + b - 1) / b; }
}
