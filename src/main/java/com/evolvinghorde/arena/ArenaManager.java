package com.evolvinghorde.arena;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.data.GenePoolData;
import com.evolvinghorde.entity.EvolvingZombie;
import com.evolvinghorde.hub.HubData;
import com.evolvinghorde.hub.HubZones;
import com.evolvinghorde.network.ArenaStatePacket;
import com.evolvinghorde.network.CoinFloatPacket;
import com.evolvinghorde.network.HordeNet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * 决斗场主循环：刷波、清波结算、金币发放、计分板同步、购买校验。
 *
 * 波次难度不是手调的：每只僵尸的基因组都从世界基因池里抽，所以"第几波"本身
 * 就等于"这个世界进化了多久"——玩家在决斗场里打到第 20 波的时候，
 * 面对的就是外面世界里同样第 20 代的产物。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArenaManager {

    private ArenaManager() {
    }

    // ------------------------------------------------------------------
    // 每 tick
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        ArenaData data = ArenaData.get(level);
        if (!data.built) {
            return;
        }
        ensureStartLever(level, data);
        if (!data.active) {
            return;
        }
        if (!anyPlayerInside(level, data)) {
            data.active = false;
            data.gapTicks = 0;
            data.pending = 0;
            data.setDirty();
            return;
        }
        if (data.pending > 0) {
            if (level.getGameTime() % EHConfig.arenaSpawnInterval() == 0) {
                spawnOne(level, data);
                data.pending--;
                data.setDirty();
            }
            return;
        }
        if (!zombiesAlive(level, data)) {
            if (data.gapTicks > 0) {
                data.gapTicks--;
                if (data.gapTicks <= 0) {
                    startWave(level, data);
                }
            } else {
                awardClear(level, data);
                data.gapTicks = EHConfig.arenaWaveGap();
                data.wave++;
                data.setDirty();
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendState(player);
        }
    }

    /** 老存档的中央灯柱换成开局拉杆；新场地在 ArenaBuilder 里直接放拉杆。 */
    private static void ensureStartLever(ServerLevel level, ArenaData data) {
        BlockPos p = data.center().above(2);
        if (!level.getBlockState(p).is(Blocks.LEVER)) {
            level.setBlock(p, Blocks.LEVER.defaultBlockState()
                    .setValue(LeverBlock.FACE, AttachFace.FLOOR), 3);
        }
    }

    /** 没有玩家站在场里就不继续刷波，避免离开后 HUD 还在倒数、场里空刷。 */
    private static boolean anyPlayerInside(ServerLevel level, ArenaData data) {
        for (ServerPlayer player : level.players()) {
            if (ArenaBuilder.inside(data.center(), player.getX(), player.getY(), player.getZ(),
                    data.radius + EHConfig.arenaBuyMargin())) {
                return true;
            }
        }
        return false;
    }

    /** 右键中央拉杆：未开局就开第一波，已开局就暂停；不依赖命令权限。 */
    @SubscribeEvent
    public static void onStartLever(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ArenaData data = ArenaData.get(level);
        if (!data.built || !event.getPos().equals(data.center().above(2))) {
            return;
        }
        if (!level.getBlockState(event.getPos()).is(Blocks.LEVER)) {
            return;
        }
        if (data.active) {
            stop(level);
            player.displayClientMessage(Component.literal("决斗场已暂停"), true);
        } else {
            start(level);
            player.displayClientMessage(Component.literal(
                    "决斗场开局 · 第 " + Math.max(1, data.wave) + " 波"), true);
        }
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------
    // 波次
    // ------------------------------------------------------------------

    public static void startWave(ServerLevel level, ArenaData data) {
        int count = Math.min(EHConfig.arenaWaveCap(), EHConfig.arenaWaveBase() + data.wave);
        data.pending = count;
        data.gapTicks = 0;
        data.setDirty();
        broadcast(level, Component.literal("第 " + Math.max(1, data.wave) + " 波来了：" + count + " 只进化僵尸"));
    }

    public static void start(ServerLevel level) {
        ArenaData data = ArenaData.get(level);
        if (!data.built) {
            return;
        }
        if (data.wave == 0) {
            data.wave = Math.max(1, EHConfig.arenaFirstWave());
        }
        data.active = true;
        data.gapTicks = 0;
        data.pending = 0;
        data.setDirty();
        startWave(level, data);
    }

    public static void stop(ServerLevel level) {
        ArenaData data = ArenaData.get(level);
        data.active = false;
        data.gapTicks = 0;
        data.pending = 0;
        data.setDirty();
    }

    private static boolean zombiesAlive(ServerLevel level, ArenaData data) {
        AABB box = new AABB(data.center()).inflate(data.radius + EHConfig.arenaKillMargin(),
                EHConfig.arenaScanHeight(), data.radius + EHConfig.arenaKillMargin());
        return !level.getEntitiesOfClass(EvolvingZombie.class, box, Entity::isAlive).isEmpty();
    }

    private static void spawnOne(ServerLevel level, ArenaData data) {
        BlockPos center = data.center();
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double radius = Math.max(0, data.radius - EHConfig.arenaRingInset());
        EvolvingZombie zombie = EvolvingHorde.EVOLVING_ZOMBIE.get().create(level);
        if (zombie == null) {
            return;
        }
        zombie.moveTo(center.getX() + Math.cos(angle) * radius,
                center.getY() + EHConfig.arenaSpawnYOffset(),
                center.getZ() + Math.sin(angle) * radius,
                level.random.nextFloat() * 360.0F, 0.0F);
        zombie.assignGenome(GenePoolData.get(level).nextGenome());
        // 打上场地标记：ArenaSpawnGuard 只放行带标记的个体，别让外面的自然生成混进来
        zombie.getPersistentData().putBoolean(ArenaSpawnGuard.ARENA_TAG, true);
        level.addFreshEntity(zombie);
    }

    private static void awardClear(ServerLevel level, ArenaData data) {
        int bonus = EHConfig.arenaClearBonusBase() + Math.max(1, data.wave) * EHConfig.arenaClearBonusPerWave();
        for (ServerPlayer player : level.players()) {
            if (!ArenaBuilder.inside(data.center(), player.getX(), player.getY(), player.getZ(),
                    data.radius + EHConfig.arenaBuyMargin())) {
                continue;
            }
            data.recordWave(player, data.wave);
            credit(player, bonus, true);
        }
        broadcast(level, Component.literal("清波奖励 +" + bonus + " 金币，准备下一波"));
    }

    // ------------------------------------------------------------------
    // 金币
    // ------------------------------------------------------------------

    /** 被杀的那只如果在决斗场内，击杀者拿钱。 */
    public static void onZombieKill(ServerPlayer player, EvolvingZombie zombie) {
        ServerLevel level = player.serverLevel();
        ArenaData data = ArenaData.get(level);
        if (!data.built || !data.active) {
            return;
        }
        if (!ArenaBuilder.inside(data.center(), zombie.getX(), zombie.getY(), zombie.getZ(),
                data.radius + EHConfig.arenaKillMargin())) {
            return;
        }
        data.addKill(player);
        credit(player, EHConfig.arenaCoinsPerKill() + Math.max(1, data.wave), false);    }

    public static void credit(ServerPlayer player, int amount, boolean bonus) {
        ServerLevel level = player.serverLevel();
        ArenaData data = ArenaData.get(level);
        data.addCoins(player, amount);
        updateScoreboard(player, data);
        sendState(player);
        HordeNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CoinFloatPacket(amount, bonus));
        int have = data.coins(player);
        player.displayClientMessage(Component.literal("+" + amount + (bonus ? "（清波）" : "") + " 金币，当前 " + have), true);
    }

    public static void buy(ServerPlayer player, int offerId) {
        ArenaShop.Offer offer = ArenaShop.byId(offerId);
        if (offer == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        ArenaData data = ArenaData.get(level);
        HubData hubData = HubData.get(level);
        boolean inHubHall = hubData.built && HubZones.within(
                hubData.origin().offset(HubZones.HALL_CX, 0, 0),
                player.getX(), player.getZ(), HubZones.HALL_HALF + 2);
        boolean inHubDuel = hubData.built && HubZones.within(
                hubData.origin().offset(HubZones.DUEL_CX, 0, 0),
                player.getX(), player.getZ(), EHConfig.duelRadius() + 2);
        if (!inHubHall && !inHubDuel
                && (!data.built || !ArenaBuilder.inside(data.center(), player.getX(), player.getY(), player.getZ(),
                        data.radius + EHConfig.arenaBuyMargin()))) {
            player.displayClientMessage(Component.literal("请站到主厅或决斗场里再用商店"), true);
            return;
        }
        if (!offer.canBuy().test(player)) {
            player.displayClientMessage(Component.literal(offer.name() + "：这份已经领过了"), true);
            return;
        }
        if (!data.spend(player, offer.price())) {
            player.displayClientMessage(Component.literal("金币不够：" + offer.name() + " 需要 " + offer.price()), true);
            return;
        }
        offer.grant().accept(player);
        updateScoreboard(player, data);
        sendState(player);
        player.displayClientMessage(Component.literal("已购买 " + offer.name() + "（-" + offer.price() + "）"), true);
    }

    public static void sendState(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ArenaData data = ArenaData.get(level);
        HordeNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), ArenaStatePacket.of(player, data));
    }

    // ------------------------------------------------------------------
    // 计分板
    // ------------------------------------------------------------------

    public static void initScoreboard(MinecraftServer server) {
        Scoreboard sb = server.getScoreboard();
        objective(sb, "eh_coins", "金币");
        objective(sb, "eh_kills", "击杀");
        objective(sb, "eh_wave", "波次");
        objective(sb, "eh_best", "最高波次");
    }

    private static Objective objective(Scoreboard sb, String name, String display) {
        Objective existing = sb.getObjective(name);
        if (existing != null) {
            return existing;
        }
        return sb.addObjective(name, ObjectiveCriteria.DUMMY, Component.literal(display),
                ObjectiveCriteria.RenderType.INTEGER);
    }

    private static void updateScoreboard(ServerPlayer player, ArenaData data) {
        Scoreboard sb = player.getScoreboard();
        sb.getOrCreatePlayerScore(player.getScoreboardName(), objective(sb, "eh_coins", "金币")).setScore(data.coins(player));
        sb.getOrCreatePlayerScore(player.getScoreboardName(), objective(sb, "eh_kills", "击杀")).setScore(data.kills(player));
        sb.getOrCreatePlayerScore(player.getScoreboardName(), objective(sb, "eh_wave", "波次")).setScore(data.wave);
        sb.getOrCreatePlayerScore(player.getScoreboardName(), objective(sb, "eh_best", "最高波次")).setScore(data.bestWave(player));
    }

    private static void broadcast(ServerLevel level, Component message) {
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(message, false);
        }
    }
}
