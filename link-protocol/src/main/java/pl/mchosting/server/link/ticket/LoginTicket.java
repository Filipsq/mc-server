package pl.mchosting.server.link.ticket;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;

/**
 * "This player was logged in on server {@code from} when they left for server {@code to} at {@code
 * issuedAt}". One owner's linked servers hand it over with {@code /serwer}: the server they leave signs
 * it with its key and stores it as a cookie, the server they land on checks it with the sender's public
 * key and logs them in without a password (see {@code LoginRules} in the plugin).
 *
 * <p>It is bound to the target and the name and lives two minutes, so a player can only use it for the
 * hop they just made. A different prefix from {@link ReturnTicket} is part of what is signed, so one kind
 * can never be passed off as the other.
 */
public record LoginTicket(String from, String to, String playerName, Instant issuedAt) {

    /** The cookie's key in the player's game: {@code mchosting:login}. */
    public static final String COOKIE_NAMESPACE = "mchosting";

    public static final String COOKIE_KEY = "login";

    /** Long enough for a transfer through a sleeping server's wake-up, short enough to be one hop. */
    public static final Duration MAX_AGE = Duration.ofMinutes(2);

    static final String PREFIX = "mchs1.";

    public enum Verdict {
        VALID,
        BAD_SIGNATURE,
        /** Signed for another of the owner's servers. */
        OTHER_SERVER,
        /** Signed for someone else: a cookie copied from another player's game. */
        OTHER_PLAYER,
        EXPIRED,
        FROM_FUTURE
    }

    public LoginTicket {
        Objects.requireNonNull(issuedAt, "issuedAt");
        if (from == null || !ReturnTicket.SERVER_ID.matcher(from).matches()) {
            throw new IllegalArgumentException("invalid from");
        }
        if (to == null || !ReturnTicket.SERVER_ID.matcher(to).matches()) {
            throw new IllegalArgumentException("invalid to");
        }
        if (playerName == null || !ReturnTicket.PLAYER_NAME.matcher(playerName).matches()) {
            throw new IllegalArgumentException("invalid player name");
        }
        issuedAt = Instant.ofEpochSecond(issuedAt.getEpochSecond());
    }

    /** The cookie's bytes: {@code mchs1.<payload>.<signature>}, both parts base64url. */
    public byte[] sign(PrivateKey key) {
        String signed = PREFIX + TicketFormat.encode(payload());
        try {
            Signature signature = Signature.getInstance(TicketFormat.ALGORITHM);
            signature.initSign(key);
            signature.update(signed.getBytes(StandardCharsets.US_ASCII));
            String sig = Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
            return (signed + "." + sig).getBytes(StandardCharsets.US_ASCII);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("not an Ed25519 private key", e);
        }
    }

    private String payload() {
        return from + "\n" + to + "\n" + playerName + "\n" + issuedAt.getEpochSecond();
    }

    /** A cookie read back from a player's game; nothing in it counts until {@link #check} says so. */
    public static final class Signed {

        private final LoginTicket ticket;
        private final byte[] signedPart;
        private final byte[] signature;

        private Signed(LoginTicket ticket, byte[] signedPart, byte[] signature) {
            this.ticket = ticket;
            this.signedPart = signedPart;
            this.signature = signature;
        }

        /** The claimed contents, only for finding the sender's key. Check before using anything else. */
        public LoginTicket unverified() {
            return ticket;
        }

        /**
         * @param key the public key of the server {@code unverified().from()} claims
         * @param me this server's id
         * @param playerName the name the player joined with
         */
        public Verdict check(PublicKey key, String me, String playerName, Instant now) {
            try {
                Signature check = Signature.getInstance(TicketFormat.ALGORITHM);
                check.initVerify(key);
                check.update(signedPart);
                if (!check.verify(signature)) {
                    return Verdict.BAD_SIGNATURE;
                }
            } catch (GeneralSecurityException e) {
                return Verdict.BAD_SIGNATURE;
            }
            if (!ticket.to().equals(me)) {
                return Verdict.OTHER_SERVER;
            }
            if (!ticket.playerName().equalsIgnoreCase(playerName)) {
                return Verdict.OTHER_PLAYER;
            }
            if (ticket.issuedAt().isAfter(now.plus(TicketCheck.CLOCK_SKEW))) {
                return Verdict.FROM_FUTURE;
            }
            if (ticket.issuedAt().isBefore(now.minus(MAX_AGE))) {
                return Verdict.EXPIRED;
            }
            return Verdict.VALID;
        }
    }

    /** Empty for no cookie, a foreign one or anything malformed. Never throws on bad input. */
    public static Optional<Signed> parse(byte[] cookie) {
        if (cookie == null || cookie.length == 0 || cookie.length > TicketFormat.MAX_BYTES) {
            return Optional.empty();
        }
        String text = new String(cookie, StandardCharsets.US_ASCII);
        int dot = text.lastIndexOf('.');
        if (!text.startsWith(PREFIX) || dot <= PREFIX.length()) {
            return Optional.empty();
        }
        try {
            Base64.Decoder decoder = Base64.getUrlDecoder();
            String payload = new String(decoder.decode(text.substring(PREFIX.length(), dot)), StandardCharsets.UTF_8);
            byte[] signature = decoder.decode(text.substring(dot + 1));
            String[] f = payload.split("\n", -1);
            if (f.length != 4) {
                return Optional.empty();
            }
            LoginTicket ticket = new LoginTicket(f[0], f[1], f[2], Instant.ofEpochSecond(Long.parseLong(f[3])));
            byte[] signedPart = text.substring(0, dot).getBytes(StandardCharsets.US_ASCII);
            return Optional.of(new Signed(ticket, signedPart, signature));
        } catch (IllegalArgumentException | DateTimeException e) {
            return Optional.empty();
        }
    }
}
