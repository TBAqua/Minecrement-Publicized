package net.minecrement.leaderboards;

import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.Rank;

import java.util.UUID;

/**
 * One entry on a leaderboard: a player's rank position and the value that placed them there.
 *
 * @param position       the 1-based leaderboard position
 * @param sortValue      the raw value used for sorting
 * @param uuid           the player's UUID
 * @param username       the player's name
 * @param rank           the player's rank
 * @param formattedValue the display-formatted value
 */
public record LeaderboardPlacement(int position, BigDouble sortValue, UUID uuid, String username, Rank rank, String formattedValue) {
}
