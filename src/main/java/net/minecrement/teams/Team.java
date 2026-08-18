package net.minecrement.teams;

import net.minecrement.playerdata.TreeUpgrade;

import java.util.Map;
import java.util.UUID;

/**
 * A team's full state. Teams accrue trophies and XP (which drive their level), have an owner, members
 * and pending invites up to a maximum size, a display tag, and a map of purchased team upgrade levels.
 *
 * @param trophies   the team's trophy balance (spent on upgrades)
 * @param level      the team's level
 * @param xp         the team's accumulated XP
 * @param owner      the owning player's UUID
 * @param members    the member UUIDs
 * @param invited    the invited (pending) player UUIDs
 * @param maxMembers the maximum member count
 * @param tag        the team's display tag
 * @param upgrades   the team's purchased upgrade levels
 */
public record Team (double trophies,
                    int level,
                    double xp,
                    UUID owner,
                    UUID[] members,
                    UUID[] invited,
                    int maxMembers,
                    String tag,
                    Map<TreeUpgrade, Integer> upgrades
) {}