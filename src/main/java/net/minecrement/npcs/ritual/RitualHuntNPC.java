package net.minecrement.npcs.ritual;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.Main;
import net.minecrement.items.BookHandler;
import net.minecrement.npcs.dialogue.DialogueHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticPositions;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

import java.time.Duration;
import java.util.*;

/**
 * Drives the Ritualist secret hunt: the spinning grass-block display that marks a hidden entrance, the
 * teleports through it, and the branching Ritualist dialogue that advances the player's
 * {@code HUNT_PROGRESS} state and ultimately rewards the candle talisman. A per-player guard prevents
 * overlapping conversations.
 */
public class RitualHuntNPC {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Set<UUID> ritualistTalking = new HashSet<>();
    private static final Random random = new Random();

    /**
     * Spawns the randomly-spinning grass-block item display that marks the hidden hunt entrance.
     */
    public static void spawnHuntDisplay() {
        EntityCreature huntDisplay = new EntityCreature(EntityType.ITEM_DISPLAY);
        huntDisplay.editEntityMeta(ItemDisplayMeta.class, meta -> {
            meta.setItemStack(ItemStack.of(Material.GRASS_BLOCK));
            meta.setScale(new Vec(-1, -1, -1));
        });

        huntDisplay.setNoGravity(true);
        huntDisplay.setInstance(Main.getInstanceContainer(), new Pos(-151.5, 23.501, 32.5, 30, 120));
        huntDisplay.setTag(Tag.String("huntdisplay"), "true");

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!huntDisplay.isActive()) return;

            huntDisplay.teleport(new Pos(-151.5, 23.501, 32.5, random.nextFloat(-180, 180), random.nextFloat(-90, 90)));
        }).repeat(Duration.ofMillis(50)).delay(Duration.ofSeconds(5)).schedule();
    }

    /**
     * Teleports a player through the hidden entrance when their hunt has reached the stage that unlocks
     * it.
     *
     * @param player the player entering the display
     */
    public static void enterHuntDisplay(Player player) {
        String huntState = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        if (huntState.equals("INVERTED_BLOCK") || huntState.equals("QUEST_DONE")) {
            player.teleport(new Pos(-1008, 163, -1013, 90, 0));
        }
    }

    /**
     * Handles interacting with the main Ritualist NPC, branching on the player's hunt progress to play
     * the appropriate dialogue, advance their state, and manage the riddle paper and ritual book.
     *
     * @param player the interacting player
     */
    public static void interactRitualist(Player player) {
        UUID uuid = player.getUuid();

        if (ritualistTalking.contains(uuid)) return;

        String huntState = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        String ritualistPrefix = "<!italic> <dark_gray>[<medium_red><bold>RITUALIST</bold><dark_gray>] <white>";

        if (huntState.equals("OBTAINED_PAPER") || huntState.equals("RITUALIST_1")) {
            ritualistTalking.add(uuid);

            if (huntState.equals("OBTAINED_PAPER")) {
                PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, "RITUALIST_1");
            }

            List<String> dialogue = new ArrayList<>();

            boolean pickaxeCorrect = PlayerData.getData(player, PlayerDataKey.PICKAXE_TIER) == 16;
            boolean helmetCorrect = PlayerData.getData(player, PlayerDataKey.HELMET_TIER) == 8;
            boolean chestplateCorrect = PlayerData.getData(player, PlayerDataKey.CHESTPLATE_TIER) == 3;
            boolean leggingsCorrect = PlayerData.getData(player, PlayerDataKey.LEGGINGS_TIER) == 12;
            boolean bootsCorrect = PlayerData.getData(player, PlayerDataKey.BOOTS_TIER) == 2;

            boolean allConditionsMet = pickaxeCorrect && helmetCorrect && chestplateCorrect && leggingsCorrect && bootsCorrect;

            if (allConditionsMet && huntState.equals("RITUALIST_1")) {
                dialogue.add("What are you doing here?");
                dialogue.add("Begin anew.");
            } else {
                if (huntState.equals("OBTAINED_PAPER")) {
                    dialogue.add("Ah... you found the paper. Welcome.");
                } else {
                    dialogue.add("Welcome back. You really need to hear it again?");
                    dialogue.add("Fine. Be a better listener next time.");
                }

                dialogue.add("Gold is not what I seek, but what I command.");
                dialogue.add("My long lost talisman, no longer in my hand.");
                dialogue.add("If you wish to join us, then I must see,");
                dialogue.add("My all mighty talisman returned to me.");
                dialogue.add("You’ll find your towering sums mean less than they appear");
                dialogue.add("For what you call fortune down there, holds no value here.");
                dialogue.add("To return what was mine, you must begin anew,");
                dialogue.add("Not as you are… but as one passed through.");
                dialogue.add("<italic>XVI - III - II - XII - VIII");
                dialogue.add("Five pieces. Five marks. Name them, and begin anew.");
            }

            DialogueHandler.dialogue(player, dialogue, 3, ritualistPrefix, () -> {
                ritualistTalking.remove(uuid);

                if (huntState.equals("OBTAINED_PAPER")) {
                    ItemStack paper = ItemStack.builder(Material.PAPER)
                            .set(DataComponents.CUSTOM_NAME, miniMessage.deserialize("<!italic><gray>Mysterious Invite"))
                            .set(DataComponents.LORE, List.of(
                                    miniMessage.deserialize("<!italic><dark_gray>Something feels off about this."),
                                    miniMessage.deserialize("<!italic><dark_gray>Some sort of invite to <black><obfuscated>ritual")
                            ))
                            .build();

                    player.getInventory().takeItemStack(paper, TransactionOption.ALL);
                }
            });
        }

        if (huntState.equals("REBIRTH_DONE") || huntState.equals("RITUALIST_2")) {
            ritualistTalking.add(uuid);

            if (huntState.equals("REBIRTH_DONE")) {
                PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, "RITUALIST_2");
            }

            List<String> dialogue = new ArrayList<>();

            if (huntState.equals("REBIRTH_DONE")) {
                dialogue.add("You returned…");
                dialogue.add("Empty handed.");
                dialogue.add("Good.");
            } else {
                dialogue.add("Welcome back.");
            }

            dialogue.add("You chose loss over gain.");
            dialogue.add("Now tell me.");
            dialogue.add("Can you resist the urge of greed?");
            dialogue.add("You let go of your future...");
            dialogue.add("Now let go of your present.");
            dialogue.add("I'll meet you in the past, where it all began.");

            if (huntState.equals("RITUALIST_2")) {
                dialogue.add("Please keep reviewing our Ritual. It seems you haven’t done that properly.");
            } else {
                dialogue.add("In the meantime, please review our ritual. It will be of importance");
            }

            dialogue.add("I'll be waiting.");

            DialogueHandler.dialogue(player, dialogue, 3, ritualistPrefix, () -> {
                ritualistTalking.remove(uuid);

                ItemStack book = BookHandler.getRitualBook();
                ItemStack[] inventoryItems = player.getInventory().getItemStacks();
                ArrayList<ItemStack> itemsArray = new ArrayList<>(Arrays.asList(inventoryItems));

                if (!itemsArray.contains(book)) {
                    player.getInventory().setItemStack(9, book);
                }
            });
        }

        if (huntState.equals("INVERTED_BLOCK")) {
            ritualistTalking.add(uuid);

            List<String> dialogue = new ArrayList<>();

            dialogue.add("You’re doing well.");
            dialogue.add("Meet me in the past, where it all began.");
            dialogue.add("I’ll meet you there.");

            DialogueHandler.dialogue(player, dialogue, 3, ritualistPrefix, () -> {
                ritualistTalking.remove(uuid);
            });
        }
    }

    /**
     * Handles interacting with the past-timeline Ritualist (reached through the hidden entrance): plays
     * the finale dialogue, completes the hunt, grants the candle talisman with a server-wide "rare drop"
     * broadcast, and returns the player to spawn.
     *
     * @param player the interacting player
     */
    public static void interactRitualistSimGrass(Player player) {
        UUID uuid = player.getUuid();

        if (ritualistTalking.contains(uuid)) return;

        String huntState = PlayerData.getData(player, PlayerDataKey.HUNT_PROGRESS);
        String ritualistPrefix = "<!italic> <dark_gray>[<medium_red><bold>RITUALIST</bold><dark_gray>] <white>";

        if (huntState.equals("INVERTED_BLOCK")) {
            ritualistTalking.add(uuid);

            PlayerData.setData(player, PlayerDataKey.HUNT_PROGRESS, "QUEST_DONE");

            List<String> dialogue = new ArrayList<>();

            dialogue.add("I see you have arrived.");
            dialogue.add("Welcome.");
            dialogue.add("This is where it all began.");
            dialogue.add("My talisman was never stolen.");
            dialogue.add("It was.. allowed to be lost.");
            dialogue.add("So that this moment could exist.");
            dialogue.add("Take it. Before time remembers what happens next.");
            dialogue.add("But understand this.");
            dialogue.add("If the talisman never disappears. I will not exist for you.");
            dialogue.add("The path you walked will be gone.");
            dialogue.add("But yet, nothing will EVER be the same.");

            DialogueHandler.dialogue(player, dialogue, 3, ritualistPrefix, () -> {
                ritualistTalking.remove(uuid);

                player.teleport(StaticPositions.SPAWN.getPos());

                List<String> currentTalismans = PlayerData.getData(player, PlayerDataKey.TALISMANS);

                List<String> updatedTalismans = new ArrayList<>(currentTalismans);

                if (!updatedTalismans.contains("candle_talisman")) {
                    updatedTalismans.add("candle_talisman");
                    PlayerData.setData(player, PlayerDataKey.TALISMANS, updatedTalismans);
                }
                PlayerData.updateTemporaryData(player);

                for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                    Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
                    onlinePlayer.playSound(StaticSounds.SECRET.getSound());
                    onlinePlayer.sendMessage(miniMessage.deserialize("<light_purple><bold>RARE DROP?<reset> "
                            + rank.getDisplayName() + " " + player.getUsername()
                            + " <gray>has <st>found a <#ffeaba><obfuscated>?????? ????????<reset><gray>! <black>sold their <dark_red>soul.")
                    );
                }
                player.sendMessage(miniMessage.deserialize("<red>[Server thread/ERROR]: Entity 'Ritualist' not found\n" +
                        "[Server thread/WARN]: Reference no longer exists"));
            });
        }
        if (huntState.equals("QUEST_DONE")) {
            ritualistTalking.add(uuid);

            List<String> dialogue = new ArrayList<>();

            dialogue.add("Welcome back.");
            dialogue.add("Please leave this place.");

            DialogueHandler.dialogue(player, dialogue, 3, ritualistPrefix, () -> {
                ritualistTalking.remove(uuid);

                player.teleport(StaticPositions.SPAWN.getPos());
            });
        }
    }
}