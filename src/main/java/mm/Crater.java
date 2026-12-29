package mm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;

public class Crater {
    static final int RADIUS = 350;
    static final int DEPTH = 100;
    private static Crater active;
    private final ServerWorld world;
    private final BlockPos center;
    private final PlayerEntity owner;
    private final List<ChunkPos> chunks = new ArrayList<>();
    private int chunk;
    private int column;

    private Crater(ServerWorld world, BlockPos center, PlayerEntity owner) {
        this.world = world;
        this.center = center;
        this.owner = owner;
        for (int x = center.getX() - RADIUS >> 4; x <= center.getX() + RADIUS >> 4; x++) {
            for (int z = center.getZ() - RADIUS >> 4; z <= center.getZ() + RADIUS >> 4; z++) chunks.add(new ChunkPos(x, z));
        }
        chunks.sort(Comparator.comparingDouble(c -> Math.hypot(c.getStartX() + 8 - center.getX(), c.getStartZ() + 8 - center.getZ())));
    }

    static boolean busy() {
        return active != null;
    }

    static void clear() {
        active = null;
    }

    static void start(ServerWorld w, BlockPos center, PlayerEntity owner, boolean burn) {
        if (busy()) return;
        active = new Crater(w, center, owner);
        Box area = new Box(center).expand(RADIUS, DEPTH, RADIUS);
        for (Entity e : w.getOtherEntities(owner, area, x -> x instanceof LivingEntity && !(x instanceof PlayerEntity) && !Magic.ally(x, owner))) {
            if (burn) e.setOnFireFor(10f);
            ((LivingEntity) e).damage(w, w.getDamageSources().indirectMagic(owner, owner), 2000f);
        }
    }

    static void tick(MinecraftServer server) {
        if (active == null) return;
        long end = System.nanoTime() + 30_000_000L;
        while (active.chunk < active.chunks.size() && System.nanoTime() < end) active.step();
        if (active.chunk >= active.chunks.size()) {
            for (net.minecraft.server.network.ServerPlayerEntity p : active.world.getPlayers()) p.sendMessage(Text.translatable("msg.magicschools.crater"), true);
            active = null;
        }
    }

    private void step() {
        ChunkPos c = chunks.get(chunk);
        int x = c.getStartX() + column % 16;
        int z = c.getStartZ() + column / 16;
        double dx = x - center.getX();
        double dz = z - center.getZ();
        double part = (dx * dx + dz * dz) / (RADIUS * RADIUS);
        BlockPos.Mutable p = new BlockPos.Mutable(x, center.getY(), z);
        if (part <= 1 && world.canEntityModifyAt(owner, p)) {
            world.getChunk(x >> 4, z >> 4);
            int floor = Math.max(world.getBottomY() + 5, center.getY() - (int) (DEPTH * (1 - part)));
            for (int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z); y > floor; y--) {
                p.setY(y);
                BlockState s = world.getBlockState(p);
                float hard = s.getHardness(world, p);
                if (s.isAir() || hard < 0 || hard > 50 || s.hasBlockEntity()) continue;
                world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
            }
        }
        if (++column == 256) {
            column = 0;
            chunk++;
        }
    }
}
