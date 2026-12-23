package pl.mchosting.server.api;

/** What happened when a player tried to join a friend. */
public enum FollowResult {
    /** The player is now in the same place as the friend. */
    JOINED,
    /** The friend is in a match; the player waits in the queue of the same game. */
    QUEUED,
    /** There is no room next to the friend, so the friend is asked to move together with the player. */
    ASKED,
    /** There is no room next to the friend right now. */
    FULL,
    /** Following is not possible there now (the source told the player why). */
    NOT_POSSIBLE
}
