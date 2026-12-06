package dev.unarmies;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Places the addon's .mcstructure files (converted to structures/NAME.json.gz) block by block, spread over ticks. */
public final class Structures {
    public static final class Data {
        public final int sx, sy, sz;
        final int[] blocks;           // x,y,z,paletteIndex ...
        final BlockState[] palette;
        final boolean[] update;       // palette entries that need neighbour updates (panes, bars, fences)
        private int[] grid;           // palette index per cell (x*sy+y)*sz+z, -1 = empty

        /** palette index at a cell of the structure, -1 when empty or outside. */
        public int at(int x, int y, int z) {
            if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return -1;
            if (grid == null) {
                grid = new int[sx * sy * sz];
                java.util.Arrays.fill(grid, -1);
                for (int i = 0; i < blocks.length; i += 4) grid[(blocks[i] * sy + blocks[i + 1]) * sz + blocks[i + 2]] = blocks[i + 3];
            }
            return grid[(x * sy + y) * sz + z];
        }

        public BlockState state(int paletteIndex) { return palette[paletteIndex]; }
        public boolean needsUpdate(int paletteIndex) { return update[paletteIndex]; }
        Data(JsonObject o) {
            JsonArray s = o.getAsJsonArray("size");
            sx = s.get(0).getAsInt(); sy = s.get(1).getAsInt(); sz = s.get(2).getAsInt();
            JsonArray b = o.getAsJsonArray("blocks");
            blocks = new int[b.size()];
            for (int i = 0; i < blocks.length; i++) blocks[i] = b.get(i).getAsInt();
            JsonArray p = o.getAsJsonArray("palette");
            palette = new BlockState[p.size()];
            update = new boolean[p.size()];
            for (int i = 0; i < palette.length; i++) {
                String str = p.get(i).getAsString();
                palette[i] = parse(str);
                update[i] = str.contains("pane") || str.contains("bars") || str.contains("fence") && !str.contains("gate");
            }
        }
    }

    private static final Map<String, Data> CACHE = new HashMap<>();

    public static Data load(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            try (InputStream in = Structures.class.getResourceAsStream("/structures/" + n + ".json.gz");
                 InputStreamReader r = new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8)) {
                return new Data(new Gson().fromJson(r, JsonObject.class));
            } catch (Exception e) { throw new RuntimeException("Cannot load structure " + n, e); }
        });
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, String v) {
        return p.getValue(v).map(x -> s.setValue(p, x)).orElse(s);
    }

    /** "minecraft:name|alt[prop=value,...]" -> BlockState; unknown blocks become air. */
    static BlockState parse(String str) {
        String props = "";
        int br = str.indexOf('[');
        String names = str;
        if (br >= 0) { names = str.substring(0, br); props = str.substring(br + 1, str.length() - 1); }
        Block block = null;
        for (String n : names.split("\\|")) {
            if (!n.contains(":")) n = "minecraft:" + n;
            block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(n)).orElse(null);
            if (block != null) break;
        }
        if (block == null) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        BlockState s = block.defaultBlockState();
        if (!props.isEmpty()) for (String kv : props.split(",")) {
            String[] p = kv.split("=");
            for (Property<?> prop : block.getStateDefinition().getProperties())
                if (prop.getName().equals(p[0])) s = with(s, prop, p[1]);
        }
        return s;
    }

    private record Job(ServerLevel level, Data d, int x0, int y0, int z0, int[] pos, Runnable done) { }
    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();
    private static final int PER_TICK = 6000;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Job j = JOBS.peekFirst();
            if (j == null) return;
            int done = 0;
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            while (done < PER_TICK && j.pos[0] < j.d.blocks.length) {
                int i = j.pos[0];
                int[] b = j.d.blocks;
                mp.set(j.x0 + b[i], j.y0 + b[i + 1], j.z0 + b[i + 2]);
                j.level.setBlock(mp, j.d.palette[b[i + 3]], j.d.update[b[i + 3]] ? 3 : 2);
                j.pos[0] += 4;
                done++;
            }
            if (j.pos[0] >= j.d.blocks.length) { JOBS.pollFirst(); if (j.done != null) j.done.run(); }
        });
    }

    /** Queue a structure; its south-west-bottom corner goes to (x0,y0,z0). */
    public static void place(ServerLevel level, String name, int x0, int y0, int z0) { place(level, name, x0, y0, z0, null); }

    public static void place(ServerLevel level, String name, int x0, int y0, int z0, Runnable done) {
        JOBS.addLast(new Job(level, load(name), x0, y0, z0, new int[]{0}, done));
    }
}
