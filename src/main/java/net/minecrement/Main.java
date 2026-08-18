package net.minecrement;

import net.bytebuddy.agent.ByteBuddyAgent;
import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.matcher.ElementMatchers;
import net.minecrement.items.BookHandler;
import net.minecrement.leaderboards.LeaderboardHandler;
import net.minecrement.npcs.ritual.RitualHuntNPC;
import net.minecrement.runes.RuneHandler;
import net.minecrement.teams.TeamHandler;
import net.minestom.server.Auth;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerPacketOutEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.anvil.AnvilLoader;
import net.minestom.server.scoreboard.TeamManager;
import net.minecrement.blocks.BlockHandler;
import net.minecrement.commands.*;
import net.minecrement.events.*;
import net.minecrement.holograms.HologramHandler;
import net.minecrement.items.ItemHandler;
import net.minecrement.npcs.NPCHandler;
import net.minecrement.playerdata.PlayerDataHandler;
import net.minecrement.regions.RegionHandler;
import net.minecrement.tebex.TebexWebhookServer;
import net.minecrement.util.*;
import org.json.JSONObject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Server entry point and bootstrap. Installs the ByteBuddy profiling agent, initialises the Minestom
 * server and world, loads the config, registers every event listener and command, starts the Tebex
 * webhook server, loads all content (items, sprites, holograms, regions, blocks, NPCs, runes, teams,
 * leaderboards) and the game loop, and exposes the shared server singletons (event handler, instance,
 * team manager, config) to the rest of the codebase.
 */
public class Main {

    private static final int PORT = 25565;
    private static final int TEBEX_WEBHOOK_PORT = 5520;

    private static GlobalEventHandler GLOBAL_EVENT_HANDLER;
    private static InstanceManager INSTANCE_MANAGER;
    private static InstanceContainer INSTANCE_CONTAINER;
    private static TeamManager TEAM_MANAGER;
    private static JSONObject CONFIG;

    /**
     * Boots the server: installs the profiling agent, starts Minestom, loads the config and all
     * content, registers events and commands, and starts listening for connections.
     *
     * @throws Exception if startup fails (e.g. the webhook server cannot bind or content fails to load)
     */
    static void main() throws Exception {

        System.setErr(new java.io.PrintStream(System.err) {
            private static boolean isSuppressed(String s) {
                return s.contains("A Java agent has been loaded dynamically")
                    || s.contains("EnableDynamicAgentLoading")
                    || s.contains("serviceability tool")
                    || s.contains("Dynamic loading of agents")
                    || s.contains("sun.misc.Unsafe")
                    || s.contains("byteBuddyAgent")
                    || s.contains("net.bytebuddy");
            }
            @Override public void write(byte[] buf, int off, int len) {
                if (!isSuppressed(new String(buf, off, len))) super.write(buf, off, len);
            }
            @Override public void println(String x) { if (!isSuppressed(x)) super.println(x); }
        });

        ByteBuddyAgent.install();

        new AgentBuilder.Default()
                .with(AgentBuilder.RedefinitionStrategy.RETRANSFORMATION)
                .with(AgentBuilder.InitializationStrategy.NoOp.INSTANCE)
                .with(AgentBuilder.TypeStrategy.Default.REDEFINE)

                .ignore(ElementMatchers.none())
                .type(ElementMatchers.nameStartsWith("net.minecrement")
                        .and(ElementMatchers.not(ElementMatchers.nameContains("profiler")))
                        .and(ElementMatchers.not(ElementMatchers.nameContains("Main"))))
                .transform((builder, typeDescription, classLoader, module, protectionDomain) ->
                        builder.visit(Advice.to(MinecrementProfiler.ProfilerAdvice.class)
                                .on(ElementMatchers.isMethod()
                                        .and(ElementMatchers.not(ElementMatchers.isAbstract()))
                                        .and(ElementMatchers.not(ElementMatchers.isNative()))))
                ).installOnByteBuddyAgent();

        System.out.println("Starting profiler");

        MinecraftServer minecraftServer = MinecraftServer.init(new Auth.Velocity("TUKOTF1oa28G"));

        MinecrementProfiler.init();

        try {
            Path path = Paths.get("config.json");
            if (!Files.exists(path)) {
                System.out.println("Config not found! Creating default...");

                List<String> startingWhitelist = new ArrayList<>();
                startingWhitelist.add("quartsify");
                startingWhitelist.add("AquaTB");
                startingWhitelist.add("MinecraftDude695");

                CONFIG = new JSONObject()
                        .put("whitelist", false)
                        .put("whitelisted_players", startingWhitelist)
                        .put("port", PORT)
                        .put("is_dev", false);
                Files.writeString(path, CONFIG.toString(4));
            } else {
                CONFIG = new JSONObject(Files.readString(path));
            }
        } catch (Exception e) {
            System.err.println("CRITICAL: Failed to load config.json!");
            e.printStackTrace();
            return;
        }

        GLOBAL_EVENT_HANDLER = MinecraftServer.getGlobalEventHandler();
        INSTANCE_MANAGER = MinecraftServer.getInstanceManager();
        INSTANCE_CONTAINER = INSTANCE_MANAGER.createInstanceContainer();
        TEAM_MANAGER = MinecraftServer.getTeamManager();

        INSTANCE_CONTAINER.setChunkLoader(new AnvilLoader("worlds/world"));

        new EAsyncPlayerConfigurationEvent();
        new EPlayerDisconnectEvent();
        new EPlayerStartStopDiggingEvent();
        new EItemDropEvent();
        new EInventoryPreClickEvent();
        new EPlayerMoveEvent();
        new EPlayerSpawnEvent();
        new EPlayerChangeHeldSlotEvent();
        new EPlayerChatEvent();
        new EPlayerEntityInteractEvent();
        new EAsyncPlayerPreLoginEvent();
        new EPlayerSwapItemEvent();
        new EPlayerBlockInteractEvent();

        GLOBAL_EVENT_HANDLER.addListener(net.minestom.server.event.player.PlayerCommandEvent.class, event -> {
            if (net.minecrement.util.StaffCheckHandler.isUnderCheck(event.getPlayer())) {
                event.setCancelled(true);
                event.getPlayer().sendMessage(net.minecrement.util.CustomMiniMessage.INSTANCE.deserialize(
                        "<x> <red>You cannot use commands during a staff check."));
            }
        });

        MinecraftServer.getSchedulerManager().buildShutdownTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                PlayerDataHandler.savePlayerData(player);
            }
            System.exit(0);
        });

        MinecraftServer.getCommandManager().register(new StopCommand());
        MinecraftServer.getCommandManager().register(new GamemodeCommand());
        MinecraftServer.getCommandManager().register(new SpawnCommand());
        MinecraftServer.getCommandManager().register(new DataCommand());
        MinecraftServer.getCommandManager().register(new StoreCommand());
        MinecraftServer.getCommandManager().register(new ClearChatCommand());
        MinecraftServer.getCommandManager().register(new TalismanCommand());
        MinecraftServer.getCommandManager().register(new PunishCommand());
        MinecraftServer.getCommandManager().register(new DiscordCommand());
        MinecraftServer.getCommandManager().register(new PayoutsCommand());
        MinecraftServer.getCommandManager().register(new AutoMineCommand());
        MinecraftServer.getCommandManager().register(new StatsCommand());
        MinecraftServer.getCommandManager().register(new RulesCommand());
        MinecraftServer.getCommandManager().register(new DailyCommand());
        MinecraftServer.getCommandManager().register(new HideCommand());
        MinecraftServer.getCommandManager().register(new GearCommand());
        MinecraftServer.getCommandManager().register(new RebirthCommand());
        MinecraftServer.getCommandManager().register(new PrestigeCommand());
        MinecraftServer.getCommandManager().register(new WarpCommand());
        MinecraftServer.getCommandManager().register(new MuteChatCommand());
        MinecraftServer.getCommandManager().register(new ShowCommand());
        MinecraftServer.getCommandManager().register(new ForceAutomineCommand());
        MinecraftServer.getCommandManager().register(new AbilityCommand());
        MinecraftServer.getCommandManager().register(new AbilityIndexCommand());
        MinecraftServer.getCommandManager().register(new WikiCommand());
        MinecraftServer.getCommandManager().register(new RingRingCommand());
        MinecraftServer.getCommandManager().register(new AscensionCommand());
        MinecraftServer.getCommandManager().register(new TranscensionCommand());
        MinecraftServer.getCommandManager().register(new SettingsCommand());
        MinecraftServer.getCommandManager().register(new TeamCommand());
        MinecraftServer.getCommandManager().register(new RunesCommand());
        MinecraftServer.getCommandManager().register(new TeleportCommand());
        MinecraftServer.getCommandManager().register(new RuneTPCommand());
        MinecraftServer.getCommandManager().register(new ShardAllCommand());
        MinecraftServer.getCommandManager().register(new SingularityCommand());
        MinecraftServer.getCommandManager().register(new RunCommand());
        MinecraftServer.getCommandManager().register(new StaffCheckCommand());
        MinecraftServer.getCommandManager().register(new LoadCustomTexturesCommand());
        MinecraftServer.getCommandManager().register(new EnchantsCommand());
        MinecraftServer.getCommandManager().register(new PurificationCommand());
        MinecraftServer.getCommandManager().register(new StatsBreakdownCommand());
        MinecraftServer.getCommandManager().register(new MasteryCommand());
        MinecraftServer.getCommandManager().register(new TokensCommand());

        if (CONFIG.optBoolean("is_dev", false)) {
            MinecraftServer.getCommandManager().register(new GetAdminCommand());
            MinecraftServer.getCommandManager().register(new GiveAllTalismansCommand());
            MinecraftServer.getCommandManager().register(new GiveEnchantCommand());
        }

        MinecraftServer.getPacketListenerManager().setPlayListener(
                net.minestom.server.network.packet.client.play.ClientQueryEntityNbtPacket.class,
                (packet, player) -> {}
        );

        MinecraftServer.setBrandName("Minecrement");

        TebexWebhookServer.startWebhookServer(TEBEX_WEBHOOK_PORT);

        int port = CONFIG.getInt("port");

        minecraftServer.start("0.0.0.0", port);

        ConsoleListener.start();

        ItemHandler.loadItems();
        net.minecrement.util.sprite.SpriteManager.init();

        GlobalFundHandler.load();

        HologramHandler.loadHolograms();

        RegionHandler.loadRegions();

        BlockHandler.loadBlocks();

        AutoSaveHandler.start();

        NPCHandler.loadNPCs();

        RuneHandler.loadRunes();

        TeamHandler.loadAllTeams();

        LeaderboardHandler.loadLeaderboard();

        RitualHuntNPC.spawnHuntDisplay();

        BookHandler.register();

        GameLoop.init();

        MinecraftServer.getBlockManager().registerHandler(
                PlayerHeadBlockHandler.INSTANCE.getKey(),
                () -> PlayerHeadBlockHandler.INSTANCE
        );

        MinecraftServer.getBlockManager().registerHandler(
                SignBlockHandler.INSTANCE.getKey(),
                () -> SignBlockHandler.INSTANCE
        );

        MinecraftServer.getBlockManager().registerHandler(
                HangingSignBlockHandler.INSTANCE.getKey(),
                () -> HangingSignBlockHandler.INSTANCE
        );

        java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicLong> packetCounts = new java.util.concurrent.ConcurrentHashMap<>();

        getGlobalEventHandler().addListener(PlayerPacketOutEvent.class, event -> {
            String key = event.getPacket().getClass().getSimpleName();
            packetCounts.computeIfAbsent(key, k -> new java.util.concurrent.atomic.AtomicLong()).incrementAndGet();
        });

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (packetCounts.isEmpty()) return;
            System.out.println("=== Packet Profiler (last 60s) ===");
            packetCounts.entrySet().stream()
                    .sorted(java.util.Map.Entry.<String, java.util.concurrent.atomic.AtomicLong>comparingByValue(
                            java.util.Comparator.comparingLong(java.util.concurrent.atomic.AtomicLong::get)).reversed())
                    .forEach(e -> System.out.printf("  %-60s %,d%n", e.getKey(), e.getValue().get()));
            System.out.println("==================================");
            packetCounts.clear();
        }).repeat(net.minestom.server.timer.TaskSchedule.seconds(60)).schedule();

    }

    /**
     * @return the server's global event handler
     */
    public static GlobalEventHandler getGlobalEventHandler() {
        return GLOBAL_EVENT_HANDLER;
    }

    /**
     * @return the main world instance container
     */
    public static InstanceContainer getInstanceContainer() {
        return INSTANCE_CONTAINER;
    }

    /**
     * @return the server's instance manager
     */
    public static InstanceManager getInstanceManager() {
        return INSTANCE_MANAGER;
    }

    /**
     * @return the server's scoreboard team manager
     */
    public static TeamManager getTeamManager() {
        return TEAM_MANAGER;
    }

    /**
     * @return the loaded server config
     */
    public static JSONObject getConfig() {
        return CONFIG;
    }

}