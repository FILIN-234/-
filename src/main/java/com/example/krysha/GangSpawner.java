package com.example.krysha;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class GangSpawner {

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || level.getGameTime() % 100L != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            checkStructures(level, player);
            if (level.getGameTime() % 6000L == 0L
                    && level.random.nextDouble() < KryshaMod.PATROL_CHANCE.get()) {
                int x = player.getBlockX() + (level.random.nextBoolean() ? 40 : -40);
                int z = player.getBlockZ() + level.random.nextInt(41) - 20;
                trySpawn(level, x, z);
            }
        }
    }

    private static void checkStructures(ServerLevel level, ServerPlayer player) {
        ChunkPos center = player.chunkPosition();
        GangData data = GangData.get(level);
        for (int x = center.x - 5; x <= center.x + 5; x++) {
            for (int z = center.z - 5; z <= center.z + 5; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (StructureStart start : chunk.getAllStarts().values()) {
                    // Подземные постройки пропускаем
                    if (!start.isValid() || start.getBoundingBox().maxY() < level.getSeaLevel()) {
                        continue;
                    }
                    long key = start.getChunkPos().toLong();
                    if (data.isChecked(key)) {
                        continue;
                    }
                    if (level.random.nextDouble() >= KryshaMod.STRUCTURE_CHANCE.get()
                            || trySpawn(level, start.getChunkPos().getMiddleBlockX(),
                                    start.getChunkPos().getMiddleBlockZ())) {
                        data.markChecked(key);
                    }
                }
            }
        }
    }

    /** Спавнит случайную банду, если место загружено и рядом нет другой. */
    private static boolean trySpawn(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return false;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        if (!level.isPositionEntityTicking(pos) || !level.getFluidState(pos.below()).isEmpty()
                || !level.getEntitiesOfClass(GangsterEntity.class, new AABB(pos).inflate(64.0D)).isEmpty()) {
            return false;
        }
        return spawnGang(level, pos, level.random.nextBoolean());
    }

    public static boolean spawnGang(ServerLevel level, BlockPos pos, boolean hostile) {
        EntityType<GangsterEntity> type = hostile ? KryshaMod.HOSTILE.get() : KryshaMod.NEUTRAL.get();
        GangsterEntity leader = type.create(level);
        if (leader == null) {
            return false;
        }
        leader.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        leader.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        leader.joinGang(leader.getUUID(), true);
        level.addFreshEntity(leader);
        spawnFollowers(level, leader);
        return true;
    }

    public static void spawnFollowers(ServerLevel level, GangsterEntity leader) {
        @SuppressWarnings("unchecked")
        EntityType<GangsterEntity> type = (EntityType<GangsterEntity>) leader.getType();
        int count = 2 + level.random.nextInt(3);
        for (int i = 0; i < count; i++) {
            GangsterEntity member = type.create(level);
            if (member == null) {
                continue;
            }
            member.moveTo(leader.getX() + level.random.nextDouble() - 0.5D, leader.getY(),
                    leader.getZ() + level.random.nextDouble() - 0.5D, leader.getYRot(), 0.0F);
            member.finalizeSpawn(level, level.getCurrentDifficultyAt(leader.blockPosition()),
                    MobSpawnType.EVENT, null, null);
            member.joinGang(leader.getUUID(), false);
            level.addFreshEntity(member);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("krysha")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("spawn")
                        .then(Commands.literal("hostile").executes(context -> command(context, true)))
                        .then(Commands.literal("neutral").executes(context -> command(context, false)))));
    }

    private static int command(CommandContext<CommandSourceStack> context, boolean hostile) {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPos.containing(source.getPosition());
        return spawnGang(source.getLevel(), pos, hostile) ? 1 : 0;
    }
}
