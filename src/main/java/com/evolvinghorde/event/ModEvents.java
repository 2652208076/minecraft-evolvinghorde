package com.evolvinghorde.event;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.algo.GenePool;
import com.evolvinghorde.algo.Trait;
import com.evolvinghorde.data.GenePoolData;
import com.evolvinghorde.entity.EvolvingZombie;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 游戏内的三个接入点：
 * <pre>
 * 1. 原版僵尸生成时按概率替换成进化僵尸（也可用 config 关掉）
 * 2. /evolvinghorde stats | top | spawn | reset 查看与干预进化
 * 3. 世界启动日志打印当前进化进度
 * </pre>
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID)
public final class ModEvents {

    private ModEvents() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!EHConfig.replaceVanilla()) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof EvolvingZombie || !(entity instanceof Zombie)) {
            return;
        }
        // 只替换普通僵尸；尸壳/溺尸/僵尸猪灵保持原样
        if (entity.getType() != EntityType.ZOMBIE) {
            return;
        }
        if (entity.getPersistentData().getBoolean("EHKeepVanilla")) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.random.nextDouble() >= EHConfig.replaceChance()) {
            return;
        }

        event.setCanceled(true);
        Vec3 position = entity.position();
        float yRot = entity.getYRot();
        double yaw = entity.getYHeadRot();

        // 取消之后下一 tick 再放新实体，避免在注册过程中改实体列表
        level.getServer().execute(() -> {
            EvolvingZombie replacement = EvolvingHorde.EVOLVING_ZOMBIE.get().create(level);
            if (replacement == null) {
                return;
            }
            replacement.moveTo(position.x, position.y, position.z, yRot, 0.0F);
            replacement.setYHeadRot((float) yaw);
            replacement.assignGenome(GenePoolData.get(level).nextGenome());
            level.addFreshEntity(replacement);
        });
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("evolvinghorde")
                .then(Commands.literal("stats").executes(ModEvents::showStats))
                .then(Commands.literal("top")
                        .executes(ctx -> showTop(ctx.getSource(), 5))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 20))
                                .executes(ctx -> showTop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "count")))))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 32))
                                .executes(ctx -> spawnZombies(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "count")))))
                .then(Commands.literal("reset").executes(ctx -> {
                    GenePoolData data = GenePoolData.get(ctx.getSource().getLevel());
                    data.pool().clear();
                    data.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("基因池已清空，进化从第 0 代重新开始"), true);
                    return 1;
                })));
    }

    private static int showStats(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        GenePoolData data = GenePoolData.get(source.getLevel());
        GenePool pool = data.pool();

        StringBuilder sb = new StringBuilder();
        sb.append("基因池 ").append(pool.size()).append('/').append(pool.capacity()).append('\n');
        if (pool.size() == 0) {
            sb.append("还没有个体入库——去杀几只进化僵尸，它们死了才算参加选种\n");
        } else {
            sb.append(String.format("代数 %d  最佳适应度 %.2f（第 %d 代）  当前变异步长 %.3f%n",
                    pool.generation(), pool.bestFitness(), pool.bestGeneration(), pool.sigma()));
        }
        sb.append(String.format("评估次数 %d  抽生次数 %d%n", pool.evaluations(), pool.spawnCount()));

        GenePool.Entry best = pool.best();
        if (best != null) {
            sb.append("最优个体性状：\n");
            for (Trait trait : Trait.ALL) {
                sb.append(String.format("  %-16s %.2f%n", trait.label, best.genome.traitValue(trait)));
            }
            sb.append(String.format("  %-16s %.3f  %-16s %.3f%n",
                    "学习率", best.genome.learningRate(), "决策温度", best.genome.temperature()));
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    private static int showTop(CommandSourceStack source, int count) {
        GenePool pool = GenePoolData.get(source.getLevel()).pool();
        List<GenePool.Entry> entries = new ArrayList<>(pool.entries());
        entries.sort(GenePool.byFitnessDesc());

        StringBuilder sb = new StringBuilder("适应度前 " + Math.min(count, entries.size()) + " 的个体：\n");
        if (entries.isEmpty()) {
            sb.append("池是空的，先用 /evolvinghorde spawn 生成一批\n");
        }
        for (int i = 0; i < Math.min(count, entries.size()); i++) {
            GenePool.Entry e = entries.get(i);
            sb.append(String.format("#%d  fit=%.2f  第%d代  HP %.1f  DMG %.1f  SPD %.3f  ARM %.1f  KILL %d%n",
                    i + 1, e.fitness, e.bornGeneration,
                    e.genome.traitValue(Trait.MAX_HEALTH),
                    e.genome.traitValue(Trait.ATTACK_DAMAGE),
                    e.genome.traitValue(Trait.MOVE_SPEED),
                    e.genome.traitValue(Trait.ARMOR),
                    e.kills));
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return entries.size();
    }

    private static int spawnZombies(CommandSourceStack source, int count) {
        ServerLevel level = source.getLevel();
        Vec3 base = source.getPosition();
        GenePoolData data = GenePoolData.get(level);

        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D / count) * i;
            double x = base.x + Math.cos(angle) * 3.0D;
            double z = base.z + Math.sin(angle) * 3.0D;
            EvolvingZombie zombie = EvolvingHorde.EVOLVING_ZOMBIE.get().create(level);
            if (zombie == null) {
                continue;
            }
            zombie.moveTo(x, base.y, z, level.random.nextFloat() * 360.0F, 0.0F);
            zombie.assignGenome(data.nextGenome());
            level.addFreshEntity(zombie);
        }
        source.sendSuccess(() -> Component.literal("已生成 " + count + " 只进化僵尸"), true);
        return count;
    }
}
