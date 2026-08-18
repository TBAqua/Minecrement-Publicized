package net.minecrement.punish;

import java.util.UUID;

/**
 * A single punishment record against a player.
 *
 * @param targetUUID     the punished player's UUID
 * @param targetUsername the punished player's name at the time
 * @param unix           the expiry epoch millis, or -1 for permanent
 * @param reason         the reason the punishment was issued for
 * @param issuerUUID     the issuing staff member's UUID
 * @param issuerUsername the issuing staff member's name
 * @param type           the punishment type (ban, mute or warn)
 * @param id             the unique id of this record
 */
public record Punishment(UUID targetUUID, String targetUsername, long unix, PunishReason reason, UUID issuerUUID, String issuerUsername, PunishmentType type, UUID id) {
}
