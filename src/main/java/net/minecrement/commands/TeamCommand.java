package net.minecrement.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataHandler;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.TeamNodesGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.MojangUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import net.minecrement.playerdata.TreeUpgrade;

/**
 * {@code /team <subcommand> ...} — the full team management command. Players can create, join, leave,
 * invite to, disband, inspect, list, kick from, transfer and chat in teams, change the team tag, and
 * open the team upgrade menu; staff (weight 120+) get admin variants to delete teams, force-kick and
 * transfer, and directly edit a team's level/xp/trophies/upgrades. Team names and tags are validated
 * and run through a leet-speak-aware profanity filter.
 */
public class TeamCommand extends Command {
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(TeamCommand.class);


    private static final List<Pattern> FILTER_PATTERNS = new ArrayList<>();
    static {
        List.of("nigger", "nigga", "niglet", "fuck", "shit", "shat", "shart", "cunt", "pussy", "dick", "vagina",
                        "boobs", "tits", "breasts", "nipples", "methamphetamine", "marijuana", "cocaine", "heroin", "kys",
                        "gay", "epstein", "faggot", "fagot", "bitch", "whore", "sex", "incest", "anal", "rape", "rapist",
                        "clit", "clitoris", "penis", "slut", "retard")
                .forEach(word -> FILTER_PATTERNS.add(createBypassPattern(word)));
    }

    /**
     * Compiles a case-insensitive regex for a filtered word that also matches common leet-speak
     * substitutions (e.g. {@code a}→{@code [a4@]}), so simple bypasses are still caught.
     *
     * @param word the base word to match
     * @return the compiled pattern
     */
    private static Pattern createBypassPattern(String word) {
        String p = word.toLowerCase()
                .replace("a", "[a4@]")
                .replace("e", "[e3€]")
                .replace("i", "[i1l!|]")
                .replace("l", "[l1|]")
                .replace("o", "[o0Q]")
                .replace("s", "[s5$]")
                .replace("t", "[t7+]")
                .replace("g", "[g69]");
        return Pattern.compile("(?i)" + p);
    }

    /**
     * Registers the {@code /team} command, its subcommand/argument suggestions and every syntax,
     * including the admin-edit and team-chat forms.
     */
    public TeamCommand() {
        super("team");

        setDefaultExecutor((sender, context) -> {
            sender.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team <create|join|leave|invite|disband|info|list|admindelete|adminedit|tag|kick|transfer>"));
            sender.playSound(StaticSounds.ERROR.getSound());
        });

        var subCommandArg = ArgumentType.String("subcommand");
        var extraArg = ArgumentType.String("extra");
        var tagArg = ArgumentType.String("tag");
        var valueArg = ArgumentType.String("value");
        var upgradeLevelArg = ArgumentType.String("upgradeLevel");

        subCommandArg.setSuggestionCallback((s, c, sug) -> {
            List.of("create", "join", "leave", "invite", "disband", "info", "list", "admindelete",
                            "upgrades", "tag", "kick", "transfer", "adminkick", "admintransfer", "adminedit", "chat")
                    .forEach(sub -> sug.addEntry(new SuggestionEntry(sub)));
        });

        extraArg.setSuggestionCallback((s, c, sug) -> {
            String sub = c.get(subCommandArg).toLowerCase();
            if (List.of("join", "info", "admindelete", "adminedit").contains(sub)) {
                TeamHandler.getLoadedTeamNames().forEach(t -> sug.addEntry(new SuggestionEntry(t)));
            } else if (sub.equals("invite")) {
                MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(p -> sug.addEntry(new SuggestionEntry(p.getUsername())));
            }
        });

        tagArg.setSuggestionCallback((s, c, sug) -> {
            String sub = c.get(subCommandArg).toLowerCase();
            if (sub.equals("adminedit")) {
                List.of("level", "xp", "trophies", "upgrade").forEach(f -> sug.addEntry(new SuggestionEntry(f)));
            }
        });

        valueArg.setSuggestionCallback((s, c, sug) -> {
            String sub = c.get(subCommandArg).toLowerCase();
            if (sub.equals("adminedit") && c.get(tagArg).equalsIgnoreCase("upgrade")) {
                for (TreeUpgrade u : TreeUpgrade.values()) {
                    if (u.isTeamUpgrade()) sug.addEntry(new SuggestionEntry(u.name()));
                }
            }
        });

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handleAdminEdit(player, context.get(extraArg), context.get(tagArg), context.get(valueArg), context.get(upgradeLevelArg));
        }, subCommandArg, extraArg, tagArg, valueArg, upgradeLevelArg);

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handleAdminEdit(player, context.get(extraArg), context.get(tagArg), context.get(valueArg), null);
        }, subCommandArg, extraArg, tagArg, valueArg);

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handle(player, context.get(subCommandArg).toLowerCase(), context.get(extraArg), context.get(tagArg));
        }, subCommandArg, extraArg, tagArg);

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handle(player, context.get(subCommandArg).toLowerCase(), context.get(extraArg), null);
        }, subCommandArg, extraArg);

        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handle(player, context.get(subCommandArg).toLowerCase(), null, null);
        }, subCommandArg);

        var chatMessageArg = ArgumentType.StringArray("chatMessage");
        addSyntax((sender, context) -> {
            if (!(sender instanceof Player player)) return;
            handleChat(player, String.join(" ", context.get(chatMessageArg)));
        }, ArgumentType.Literal("chat"), chatMessageArg);
    }

    /**
     * Dispatches a non-admin-edit team subcommand (create, tag, admindelete, info, invite, join, leave,
     * disband, upgrades, list, kick, transfer, adminkick, admintransfer), validating membership,
     * ownership and permissions and giving feedback for each.
     *
     * @param player the player running the command
     * @param sub    the subcommand
     * @param extra  the first argument (team or player name), or {@code null}
     * @param tag    the second argument (tag or secondary name), or {@code null}
     */
    private void handle(Player player, String sub, String extra, String tag) {
        String currentTeamName = PlayerData.getData(player, PlayerDataKey.TEAM);
        boolean hasTeam = currentTeamName != null && !currentTeamName.isEmpty();
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);

        switch (sub) {
            case "create" -> {
                if (hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You are already in a team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                if (extra == null || tag == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team create <name> <tag>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                if (extra.length() < 3 || extra.length() > 12 || !extra.matches("^[a-zA-Z0-9]+$") || isFiltered(extra)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid team name! (3-12 chars, alphanumeric, no profanity)"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                if (tag.length() < 3 || tag.length() > 4 || !tag.matches("^[a-zA-Z]+$") || isFiltered(tag)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid team tag! (3-4 chars, letters only, no profanity)"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (TeamHandler.createTeam(extra, player.getUuid(), tag.toUpperCase())) {
                    PlayerData.setData(player, PlayerDataKey.TEAM, extra.toLowerCase());
                    PlayerData.setData(player, PlayerDataKey.TEAM_TAG, tag.toUpperCase());
                    player.sendMessage(miniMessage.deserialize("<check> <green>Team <yellow>" + extra + " <green>with tag <yellow>" + tag.toUpperCase() + " <green>has been created!"));
                    player.playSound(StaticSounds.SUCCESS.getSound());
                } else {
                    player.sendMessage(miniMessage.deserialize("<x> <red>That team name is already taken!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                }
            }

            case "tag" -> {
                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You aren't in a team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(currentTeamName);
                if (team == null) return;

                if (!team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Only the owner can change the team tag!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team tag <new_tag>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                String newTag = extra.toUpperCase();


                if (extra.length() < 3 || extra.length() > 4 || !extra.matches("^[a-zA-Z]+$") || isFiltered(extra)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid team tag! (3-4 chars, letters only, no profanity)"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                Team updated = new Team(team.trophies(), team.level(), team.xp(), team.owner(), team.members(), team.invited(), team.maxMembers(), newTag, team.upgrades());
                TeamHandler.modifyTeam(currentTeamName, updated);


                for (UUID memberId : team.members()) {

                    PlayerDataHandler.setOfflineData(memberId, PlayerDataKey.TEAM_TAG, newTag);


                    Player member = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberId);
                    if (member != null) {
                        PlayerData.setData(member, PlayerDataKey.TEAM_TAG, newTag);
                        member.sendMessage(miniMessage.deserialize("<check> <green>Your team's tag has been updated to <yellow>" + newTag));

                    }
                }

                player.playSound(StaticSounds.SUCCESS.getSound());
            }

            case "admindelete" -> {
                if (rank.getWeight() < 120) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You do not have permission to use this!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                if (extra == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team admindelete <name>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(extra);
                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                for (UUID memberId : team.members()) {
                    PlayerDataHandler.setOfflineData(memberId, PlayerDataKey.TEAM, "");
                    PlayerDataHandler.setOfflineData(memberId, PlayerDataKey.TEAM_TAG, "");
                    Player p = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberId);
                    if (p != null) PlayerData.setData(p, PlayerDataKey.TEAM, "");
                    if (p != null) PlayerData.setData(p, PlayerDataKey.TEAM_TAG, "");
                }

                TeamHandler.removeTeam(extra);
                player.sendMessage(miniMessage.deserialize("<check> <green>Admin deleted team: <yellow>" + extra));
                player.playSound(StaticSounds.SUCCESS.getSound());
            }


            case "info" -> {

                String target = (extra == null || extra.isEmpty()) ? currentTeamName : extra;


                if (target == null || target.isEmpty()) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Please specify a team or join one."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(target);
                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                player.sendMessage(miniMessage.deserialize("<gray>----- <medium_green><bold>" + target.toUpperCase() + "<reset> <gray>-----"));
                player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Level: <team_level_" + team.level() + ">"));


                player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>XP: " + team.xp() + "<dark_gray>/<light_gray>" + TeamHandler.getXPRequired(target)));

                player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Trophies: <trophies:" + team.trophies() + ">"));
                player.sendMessage(miniMessage.deserialize(" <dark_gray>" + StaticSymbols.DIAMOND.getSymbol() + " <white>Team Members: <light_gray>" + team.members().length + "<dark_gray>/<light_gray>" + team.maxMembers()));
            }

            case "invite" -> {
                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You aren't in a team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(currentTeamName);

                if (!team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Only the owner can invite!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Player target = MinecraftServer.getConnectionManager().findOnlinePlayer(extra);

                if (target == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Player not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> invited = new ArrayList<>(Arrays.asList(team.invited()));

                if (invited.contains(target.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Already invited!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> members = new ArrayList<>(Arrays.asList(team.members()));

                if (members.contains(target.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Already in the team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                invited.add(target.getUuid());
                Team updated = new Team(team.trophies(), team.level(), team.xp(), team.owner(), team.members(), invited.toArray(new UUID[0]), team.maxMembers(), team.tag(), team.upgrades());
                TeamHandler.modifyTeam(currentTeamName, updated);
                player.sendMessage(miniMessage.deserialize("<check> <green>Invited <white>" + target.getUsername() + " <green>to the team."));
                target.sendMessage(miniMessage.deserialize("<check> <green>You've been invited to join team <yellow>" + currentTeamName + "<green>! Use /team join " + currentTeamName));
                player.playSound(StaticSounds.SUCCESS.getSound());
            }

            case "join" -> {

                if (hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Leave your current team first!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team join <name>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(extra);

                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team doesn't exist."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (team.members().length >= team.maxMembers()) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>That team is full!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> invited = Arrays.asList(team.invited());

                if (!invited.contains(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You aren't invited to this team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> newMembers = new ArrayList<>(Arrays.asList(team.members()));
                newMembers.add(player.getUuid());
                List<UUID> newInvited = invited.stream().filter(id -> !id.equals(player.getUuid())).toList();
                Team updated = new Team(team.trophies(), team.level(), team.xp(), team.owner(), newMembers.toArray(new UUID[0]), newInvited.toArray(new UUID[0]), team.maxMembers(), team.tag(), team.upgrades());
                TeamHandler.modifyTeam(extra, updated);
                PlayerData.setData(player, PlayerDataKey.TEAM, extra.toLowerCase());
                PlayerData.setData(player, PlayerDataKey.TEAM_TAG, team.tag().toUpperCase());
                player.sendMessage(miniMessage.deserialize("<check> <green>Successfully joined <yellow>" + extra));

                for (UUID id : newMembers) {
                    Player member = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(id);
                    if (member != null) {
                        member.sendMessage(miniMessage.deserialize("<check> <green>" + player.getUsername() + " has joined the team."));
                        member.playSound(StaticSounds.SUCCESS.getSound());
                    }
                }

                player.playSound(StaticSounds.SUCCESS.getSound());
            }

            case "leave" -> {
                if (!hasTeam) return;
                Team team = TeamHandler.getTeam(currentTeamName);

                if (team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Owners cannot leave. Use /team disband."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> newMembers = Arrays.stream(team.members()).filter(id -> !id.equals(player.getUuid())).toList();
                Team updated = new Team(team.trophies(), team.level(), team.xp(), team.owner(), newMembers.toArray(new UUID[0]), team.invited(), team.maxMembers(), team.tag(), team.upgrades());
                TeamHandler.modifyTeam(currentTeamName, updated);
                PlayerData.setData(player, PlayerDataKey.TEAM, "");
                PlayerData.setData(player, PlayerDataKey.TEAM_TAG, "");
                player.sendMessage(miniMessage.deserialize("<check> <green>You left the team."));
                for (UUID id : newMembers) {
                    Player p = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(id);
                    if (p != null) {
                        p.sendMessage(miniMessage.deserialize("<check> <green>" + player.getUsername() + " has left the team."));
                        p.playSound(StaticSounds.SUCCESS.getSound());
                    }
                }
                player.playSound(StaticSounds.SUCCESS.getSound());
            }

            case "disband" -> {

                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You are not in a team."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(currentTeamName);

                if (!team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Only the owner can disband the team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                for (UUID memberId : team.members()) {
                    Player p = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberId);
                    PlayerDataHandler.setOfflineData(memberId, PlayerDataKey.TEAM, "");
                    PlayerDataHandler.setOfflineData(memberId, PlayerDataKey.TEAM_TAG, "");
                    if (p != null) {
                        PlayerData.setData(p, PlayerDataKey.TEAM, "");
                        PlayerData.setData(p, PlayerDataKey.TEAM_TAG, "");
                        p.sendMessage(miniMessage.deserialize("<check> <green>" + player.getUsername() + " has disbanded the team."));
                        p.playSound(StaticSounds.SUCCESS.getSound());
                    }
                }
                TeamHandler.removeTeam(currentTeamName);
                player.sendMessage(miniMessage.deserialize("<check> <green>Team disbanded."));
                player.playSound(StaticSounds.SUCCESS.getSound());
            }

            case "upgrades" -> {

                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You are not in a team."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                InventoryGUIHandler.openGUI(player, new TeamNodesGUI());
            }

            case "list" -> {
                String targetName = (extra == null || extra.isEmpty()) ? currentTeamName : extra;

                if (targetName == null || targetName.isEmpty()) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Please specify a team or join one."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(targetName);
                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                player.sendMessage(miniMessage.deserialize("<gray>----- <medium_green><bold>" + targetName.toUpperCase() + " MEMBERS<reset> <gray>-----"));

                for (UUID memberId : team.members()) {
                    Player onlineMember = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberId);
                    boolean isOwner = team.owner().equals(memberId);
                    String status = (onlineMember != null) ? "<green>●" : "<red>○";
                    String prefix = isOwner ? "<gold><bold>[Owner] " : "<gray>";

                    if (onlineMember != null) {
                        player.sendMessage(miniMessage.deserialize(" " + status + " " + prefix + onlineMember.getUsername()));
                    } else {

                        MojangUtil.getNameFromUUID(memberId).thenAccept(name -> {
                            String finalName = (name != null) ? name : "Unknown (" + memberId.toString().substring(0, 8) + ")";
                            player.sendMessage(miniMessage.deserialize(" " + status + " " + prefix + finalName));
                        });
                    }
                }
            }

            case "kick" -> {
                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You aren't in a team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(currentTeamName);
                if (!team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Only the owner can kick members!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team kick <player_name>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                Player onlineTarget = MinecraftServer.getConnectionManager().findOnlinePlayer(extra);
                if (onlineTarget != null) {
                    performKick(player, team, currentTeamName, onlineTarget.getUuid(), onlineTarget.getUsername(), onlineTarget);
                    return;
                }


                MojangUtil.getUUIDFromName(extra).thenAccept(targetUUID -> {
                    if (targetUUID == null) {
                        player.sendMessage(miniMessage.deserialize("<x> <red>Player not found (Mojang API)."));
                        player.playSound(StaticSounds.ERROR.getSound());
                        return;
                    }

                    performKick(player, team, currentTeamName, targetUUID, extra, null);
                });
            }

            case "transfer" -> {
                if (!hasTeam) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You aren't in a team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(currentTeamName);
                if (!team.owner().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Only the owner can transfer ownership!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team transfer <player>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Player target = MinecraftServer.getConnectionManager().findOnlinePlayer(extra);
                if (target == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Player not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (target.getUuid().equals(player.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You are already the owner!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                List<UUID> membersList = Arrays.asList(team.members());
                if (!membersList.contains(target.getUuid())) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>The new owner must be a member of the team!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team updated = new Team(team.trophies(), team.level(), team.xp(), target.getUuid(), team.members(), team.invited(), team.maxMembers(), team.tag(), team.upgrades());
                TeamHandler.modifyTeam(currentTeamName, updated);

                player.sendMessage(miniMessage.deserialize("<check> <green>Ownership transferred to <white>" + target.getUsername()));
                target.sendMessage(miniMessage.deserialize("<check> <green>You are now the owner of <yellow>" + currentTeamName));
                target.playSound(StaticSounds.SUCCESS.getSound());
                player.playSound(StaticSounds.SUCCESS.getSound());
            }



            case "adminkick" -> {
                if (rank.getWeight() < 120) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You do not have permission!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null || tag == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team adminkick <team> <player>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(extra);
                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }


                String targetPlayerName = tag;

                Player onlineTarget = MinecraftServer.getConnectionManager().findOnlinePlayer(targetPlayerName);
                if (onlineTarget != null) {
                    performKick(player, team, extra, onlineTarget.getUuid(), onlineTarget.getUsername(), onlineTarget);
                    return;
                }

                MojangUtil.getUUIDFromName(targetPlayerName).thenAccept(targetUUID -> {
                    if (targetUUID == null) {
                        player.sendMessage(miniMessage.deserialize("<x> <red>Player not found."));
                        player.playSound(StaticSounds.ERROR.getSound());
                        return;
                    }
                    performKick(player, team, extra, targetUUID, targetPlayerName, null);
                });
            }

            case "admintransfer" -> {
                if (rank.getWeight() < 120) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You do not have permission!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                if (extra == null || tag == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team admintransfer <team> <new_owner>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                Team team = TeamHandler.getTeam(extra);
                if (team == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                String targetOwnerName = tag;
                String finalTeamName = extra;

                Player onlineTarget = MinecraftServer.getConnectionManager().findOnlinePlayer(targetOwnerName);
                if (onlineTarget != null) {
                    performAdminTransfer(player, team, finalTeamName, onlineTarget.getUuid(), onlineTarget.getUsername(), onlineTarget);
                    return;
                }

                MojangUtil.getUUIDFromName(targetOwnerName).thenAccept(targetUUID -> {
                    if (targetUUID == null) {
                        player.sendMessage(miniMessage.deserialize("<x> <red>Player not found."));
                        player.playSound(StaticSounds.ERROR.getSound());
                        return;
                    }
                    performAdminTransfer(player, team, finalTeamName, targetUUID, targetOwnerName, null);
                });
            }
        }
    }

    /**
     * Broadcasts a team-chat message to all online members of the sender's team, rejecting it if the
     * sender has no team or the message fails the profanity filter, and logging it.
     *
     * @param player  the sending player
     * @param message the chat message
     */
    private void handleChat(Player player, String message) {
        String teamName = PlayerData.getData(player, PlayerDataKey.TEAM);
        if (teamName == null || teamName.isEmpty()) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You are not in a team!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        if (isFiltered(message)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>Your message contains inappropriate content."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        Team team = TeamHandler.getTeam(teamName);
        if (team == null) return;

        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        String formatted = "<!italic><medium_green>[Team] " + rank.getDisplayName() + " "
                + player.getUsername() + " <gray>» <white>" + message;

        for (UUID memberId : team.members()) {
            Player member = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberId);
            if (member != null) member.sendMessage(miniMessage.deserialize(formatted));
        }

        log.info("[TEAM CHAT] [{}] {}: {}", teamName.toUpperCase(), player.getUsername(), message);
    }

    /**
     * Admin-edits a team field (level, xp, trophies, or an upgrade level). Requires weight 120+ and
     * reports invalid numbers, unknown upgrades or unknown fields. Setting an upgrade to level 0 or
     * below removes it.
     *
     * @param player       the staff member
     * @param teamName     the team to edit
     * @param field        the field to edit
     * @param value        the new value (or upgrade name for the upgrade field)
     * @param upgradeLevel the upgrade level, for the upgrade field
     */
    private void handleAdminEdit(Player player, String teamName, String field, String value, String upgradeLevel) {
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        if (rank.getWeight() < 120) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You do not have permission!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        if (teamName == null || field == null || value == null) {
            player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team adminedit <team> <level|xp|trophies|upgrade> <value> [upgradeLevel]"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        Team team = TeamHandler.getTeam(teamName);
        if (team == null) {
            player.sendMessage(miniMessage.deserialize("<x> <red>Team not found."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        switch (field.toLowerCase()) {
            case "level" -> {
                try {
                    int newLevel = Integer.parseInt(value);
                    TeamHandler.setLevel(teamName, newLevel);
                    player.sendMessage(miniMessage.deserialize("<check> <green>Set level of <yellow>" + teamName + " <green>to <white>" + newLevel));
                    player.playSound(StaticSounds.SUCCESS.getSound());
                } catch (NumberFormatException e) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid number: " + value));
                    player.playSound(StaticSounds.ERROR.getSound());
                }
            }
            case "xp" -> {
                try {
                    double newXP = Double.parseDouble(value);
                    TeamHandler.setXP(teamName, newXP);
                    player.sendMessage(miniMessage.deserialize("<check> <green>Set XP of <yellow>" + teamName + " <green>to <white>" + newXP));
                    player.playSound(StaticSounds.SUCCESS.getSound());
                } catch (NumberFormatException e) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid number: " + value));
                    player.playSound(StaticSounds.ERROR.getSound());
                }
            }
            case "trophies" -> {
                try {
                    double newTrophies = Double.parseDouble(value);
                    TeamHandler.setTrophies(teamName, newTrophies);
                    player.sendMessage(miniMessage.deserialize("<check> <green>Set trophies of <yellow>" + teamName + " <green>to <white>" + newTrophies));
                    player.playSound(StaticSounds.SUCCESS.getSound());
                } catch (NumberFormatException e) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid number: " + value));
                    player.playSound(StaticSounds.ERROR.getSound());
                }
            }
            case "upgrade" -> {
                if (upgradeLevel == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Usage: /team adminedit <team> upgrade <upgrade_name> <level>"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                TreeUpgrade upgrade;
                try {
                    upgrade = TreeUpgrade.valueOf(value.toUpperCase());
                } catch (IllegalArgumentException e) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Unknown upgrade: " + value));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                int newLevel;
                try {
                    newLevel = Integer.parseInt(upgradeLevel);
                } catch (NumberFormatException e) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Invalid level: " + upgradeLevel));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                Map<TreeUpgrade, Integer> upgrades = new HashMap<>(team.upgrades());
                if (newLevel <= 0) {
                    upgrades.remove(upgrade);
                } else {
                    upgrades.put(upgrade, newLevel);
                }
                TeamHandler.modifyTeam(teamName, new Team(
                        team.trophies(), team.level(), team.xp(), team.owner(),
                        team.members(), team.invited(), team.maxMembers(), team.tag(), upgrades
                ));
                String action = newLevel <= 0 ? "Removed" : "Set to level " + newLevel + ":";
                player.sendMessage(miniMessage.deserialize("<check> <green>" + action + " <yellow>" + upgrade.name() + " <green>on team <yellow>" + teamName));
                player.playSound(StaticSounds.SUCCESS.getSound());
            }
            default -> {
                player.sendMessage(miniMessage.deserialize("<x> <red>Unknown field: <white>" + field + "<red>. Use: level, xp, trophies, upgrade"));
                player.playSound(StaticSounds.ERROR.getSound());
            }
        }
    }

    /**
     * Admin-transfers ownership of a team to a member, validating that the new owner is actually in the
     * team and notifying both the admin and (if online) the new owner.
     *
     * @param admin        the staff member
     * @param team         the team being modified
     * @param teamName     the team's name
     * @param newOwnerUUID the new owner's UUID
     * @param newOwnerName the new owner's name
     * @param onlineTarget the new owner if online, otherwise {@code null}
     */
    private void performAdminTransfer(Player admin, Team team, String teamName, UUID newOwnerUUID, String newOwnerName, Player onlineTarget) {
        List<UUID> membersList = Arrays.asList(team.members());

        if (!membersList.contains(newOwnerUUID)) {
            admin.sendMessage(miniMessage.deserialize("<x> <red>" + newOwnerName + " is not a member of team " + teamName + "!"));
            admin.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        Team updated = new Team(team.trophies(), team.level(), team.xp(), newOwnerUUID, team.members(), team.invited(), team.maxMembers(), team.tag(), team.upgrades());
        TeamHandler.modifyTeam(teamName, updated);

        admin.sendMessage(miniMessage.deserialize("<check> <green>Admin: Transferred <yellow>" + teamName + " <green>to <white>" + newOwnerName));
        admin.playSound(StaticSounds.SUCCESS.getSound());

        if (onlineTarget != null) {
            onlineTarget.sendMessage(miniMessage.deserialize("<check> <green>An admin has made you the owner of <yellow>" + teamName));
            onlineTarget.playSound(StaticSounds.SUCCESS.getSound());
        }
    }

    /**
     * Checks input against the profanity filter, normalising away accents and (separately) stripping
     * non-alphanumerics so spaced-out or decorated bypasses are still matched.
     *
     * @param input the text to check
     * @return {@code true} if the text matches a filtered pattern
     */
    private boolean isFiltered(String input) {
        String processed = Normalizer.normalize(input, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String stripped = processed.replaceAll("[^a-zA-Z0-9]", "");
        for (Pattern pattern : FILTER_PATTERNS) {
            if (pattern.matcher(processed).find() || pattern.matcher(stripped).find()) return true;
        }
        return false;
    }

    /**
     * Removes a member from a team (used by both owner kick and admin kick), clearing their team data
     * online and offline. Rejects kicking yourself or a non-member.
     *
     * @param admin        the player issuing the kick
     * @param team         the team being modified
     * @param teamName     the team's name
     * @param targetUUID   the member to remove
     * @param targetName   the member's name
     * @param onlineTarget the member if online, otherwise {@code null}
     */
    private void performKick(Player admin, Team team, String teamName, UUID targetUUID, String targetName, Player onlineTarget) {
        if (targetUUID.equals(admin.getUuid())) {
            admin.sendMessage(miniMessage.deserialize("<x> <red>You cannot kick yourself!"));
            admin.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        List<UUID> membersList = new ArrayList<>(Arrays.asList(team.members()));
        if (!membersList.contains(targetUUID)) {
            admin.sendMessage(miniMessage.deserialize("<x> <red>That player is not in your team!"));
            admin.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        membersList.remove(targetUUID);
        Team updated = new Team(team.trophies(), team.level(), team.xp(), team.owner(), membersList.toArray(new UUID[0]), team.invited(), team.maxMembers(), team.tag(), team.upgrades());
        TeamHandler.modifyTeam(teamName, updated);

        PlayerDataHandler.setOfflineData(targetUUID, PlayerDataKey.TEAM, "");
        PlayerDataHandler.setOfflineData(targetUUID, PlayerDataKey.TEAM_TAG, "");

        if (onlineTarget != null) {
            PlayerData.setData(onlineTarget, PlayerDataKey.TEAM, "");
            PlayerData.setData(onlineTarget, PlayerDataKey.TEAM_TAG, "");
            onlineTarget.sendMessage(miniMessage.deserialize("<x> <red>You have been kicked from the team."));
        }

        admin.sendMessage(miniMessage.deserialize("<check> <green>Kicked <white>" + targetName + " <green>from the team."));
        admin.playSound(StaticSounds.SUCCESS.getSound());
    }
}