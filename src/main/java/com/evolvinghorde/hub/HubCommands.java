package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.GameplayMode;
import com.evolvinghorde.arena.ArenaData;
import com.evolvinghorde.perk.Perks;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 庄园命令：/ehhub build | maze | parkour [leave] | guide | mode | hall <1-5> | buy <属性> | skill <技能> | equip <槽> <技能> | info
 *
 * 单独一个根命令名，不去挤 /evolvinghorde：老命令的行为一点没动，
 * 装了这个模组但不开庄园的人不会看到新东西。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HubCommands {

    private HubCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("ehhub")
                .then(Commands.literal("build")
                        .executes(ctx -> build(ctx.getSource())))
                .then(Commands.literal("maze")
                        .executes(ctx -> maze(ctx.getSource())))
                .then(Commands.literal("parkour")
                        .executes(ctx -> parkour(ctx.getSource()))
                        .then(Commands.literal("leave")
                                .executes(ctx -> leaveParkour(ctx.getSource()))))
                .then(Commands.literal("ai")
                        .executes(ctx -> ai(ctx.getSource())))
                .then(Commands.literal("guide")
                        .executes(ctx -> guide(ctx.getSource())))
                .then(Commands.literal("hall")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("tier", IntegerArgumentType.integer(1, 5))
                                .executes(ctx -> hall(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier")))))
                .then(Commands.literal("buy")
                        .then(Commands.argument("attr", StringArgumentType.word())
                                .executes(ctx -> buy(ctx.getSource(), StringArgumentType.getString(ctx, "attr")))))
                .then(Commands.literal("skill")
                        .then(Commands.argument("skill", StringArgumentType.word())
                                .executes(ctx -> skill(ctx.getSource(), StringArgumentType.getString(ctx, "skill")))))
                .then(Commands.literal("equip")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, 4))
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .executes(ctx -> equip(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "slot"),
                                                StringArgumentType.getString(ctx, "skill"))))))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource())))
                .then(Commands.literal("mode")
                        .executes(ctx -> mode(ctx.getSource())))
                .then(Commands.literal("gun")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> gun(ctx.getSource()))));
    }

    private static int build(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        ServerPlayer player = source.getPlayer();
        HubData hub = HubData.get(level);
        // 已经建过的世界重铺时沿用原原点，避免站在庄园边缘执行 build 把整座庄园搬走。
        BlockPos center = hub.built
                ? hub.origin()
                : (player != null ? player.blockPosition().below() : EHConfig.hubOrigin());
        int top = HubBuilder.surfaceTop(level, center, 94);
        BlockPos origin = new BlockPos(center.getX(), center.getY(), center.getZ());
        int cleared = Math.max(0, top - origin.getY());
        HubBuilder.levelSite(level, origin, 94);
        HubBuilder.build(level, origin);
        hub.markBuilt(origin);
        level.setDefaultSpawnPos(origin.offset(0, 1, -44), 0.0F);
        if (player != null) {
            com.evolvinghorde.arena.ArenaManager.sendState(player);
        }
        source.sendSuccess(() -> Component.literal("庄园已铺好：原点 " + origin.toShortString()
                + "，范围内高出地面 " + cleared + " 格的地形已清空，出生点移到庄园门内侧"), true);
        return 1;
    }

    private static int maze(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            source.sendFailure(Component.literal("先 /ehhub build 把庄园建出来"));
            return 0;
        }
        HubBuilder.maze(level, hub.origin());
        source.sendSuccess(() -> Component.literal("迷宫已按新布局重铺：入口朝庄园（北），单路径、有顶"), true);
        return 1;
    }

    private static int parkour(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            source.sendFailure(Component.literal("先 /ehhub build 把庄园建出来"));
            return 0;
        }
        HubBuilder.parkour(level, hub.origin());
        source.sendSuccess(() -> Component.literal(
                "跑酷区已重铺：标准塔 3 段 14 跳（段首检查点）+ 西侧精准线 6 块 1×1（7 跳，无检查点）；标准首次 +"
                        + EHConfig.parkReward() + "，精准首次 +" + EHConfig.parkPrecisionReward()), true);
        return 1;
    }

    private static int leaveParkour(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能退出跑酷"));
            return 0;
        }
        return HubManager.exitParkour(player) ? 1 : 0;
    }

    private static int guide(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            source.sendFailure(Component.literal("先 /ehhub build 把庄园建出来"));
            return 0;
        }
        HubBuilder.guide(level, hub.origin());
        source.sendSuccess(() -> Component.literal(
                "导览已重铺：地图图例、传送目的地牌、跑酷入口的“按退格键退出”提示都刷新了"), true);
        return 1;
    }

    private static int ai(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            source.sendFailure(Component.literal("先 /ehhub build 把庄园建出来"));
            return 0;
        }
        HubBuilder.rebrand(level, hub.origin());
        HubBuilder.aiTerminal(level, hub.origin());
        source.sendSuccess(() -> Component.literal("AI 接入台已重铺：出生点北侧，含 Blockpilot MCP/CLI 说明牌；旧门牌已改为“西郊庄园”"), true);
        return 1;
    }

    private static int hall(CommandSourceStack source, int tier) {
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            source.sendFailure(Component.literal("先 /ehhub build 把庄园建出来"));
            return 0;
        }
        HubManager.setHallTier(level, hub, tier);
        source.sendSuccess(() -> Component.literal("刷怪大厅档位 = " + tier + "，僵尸代际 "
                + hub.hallGeneration() + "，厅内已按新档重刷"), true);
        return 1;
    }

    private static int buy(CommandSourceStack source, String attr) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能买成长"));
            return 0;
        }
        return Perks.buy(player, attr.toLowerCase()) ? 1 : 0;
    }

    private static int skill(CommandSourceStack source, String skill) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能学技能"));
            return 0;
        }
        return Perks.unlockSkill(player, skill.toLowerCase()) ? 1 : 0;
    }

    private static int equip(CommandSourceStack source, int slot, String skill) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能装配技能"));
            return 0;
        }
        return Perks.equip(player, slot, skill.toLowerCase()) ? 1 : 0;
    }

    private static int gun(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能领枪"));
            return 0;
        }
        return com.evolvinghorde.compat.GunCompat.giveKit(player) ? 1 : 0;
    }

    private static int mode(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("玩法模式：" + GameplayMode.describe(source.getLevel())), false);
        return 1;
    }

    private static int info(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        ServerLevel level = source.getLevel();
        HubData hub = HubData.get(level);
        StringBuilder sb = new StringBuilder();
        sb.append("庄园：").append(hub.built ? "已建" : "未建").append("，原点 ")
                .append(hub.built ? hub.origin().toShortString() : "—").append("\n");
        sb.append("AI 接口：Blockpilot 1.4.2（本地 MCP/CLI；/ehhub ai 可重铺出生点接入台）\n");
        sb.append("跑酷中按退格键（或 /ehhub parkour leave）退出，回大厅且本次不计成绩\n");
        sb.append("决斗场：进场地右键中央拉杆开局，按 B 打开商店（F/G 是技能键）\n");
        sb.append("地图图例 / 传送牌 / 出口提示：/ehhub guide 可单独重铺\n");
        sb.append("刷怪大厅档位 ").append(hub.tier()).append("，代际 ").append(hub.hallGeneration()).append("\n");
        if (player != null) {
            ArenaData arena = ArenaData.get(level);
            sb.append("金币 ").append(arena.coins(player)).append("，决斗等级 ").append(HubManager.duelLevel(player)).append("\n");
            long parkMs = HubManager.parkourBestMillis(player);
            long precisionMs = HubManager.parkourBestMillis(player, true);
            sb.append("标准塔最佳 ").append(parkMs > 0 ? ParkourCourse.formatTime(parkMs) + " 秒" : "暂无")
                    .append("，精准线最佳 ").append(precisionMs > 0 ? ParkourCourse.formatTime(precisionMs) + " 秒" : "暂无")
                    .append("\n");
            for (String attr : Perks.ATTRS) {
                sb.append(Perks.name(attr)).append(" ").append(Perks.level(player, attr))
                        .append("/").append(Perks.maxLevel(attr)).append("  ");
            }
            sb.append("\n已学技能：");
            for (String skill : Perks.SKILLS) {
                if (Perks.unlocked(player, skill)) {
                    sb.append(skill).append(" ");
                }
            }
            sb.append("｜装配：");
            for (int i = 1; i <= EHConfig.perkSlots(); i++) {
                String s = Perks.equipped(player, i);
                sb.append(i).append("=").append(s.isEmpty() ? "空" : s).append(" ");
            }
        }
        source.sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }
}
