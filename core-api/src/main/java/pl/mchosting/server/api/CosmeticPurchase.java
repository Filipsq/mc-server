package pl.mchosting.server.api;

/** What happened when a player tried to buy a cosmetic with mcoins. */
public enum CosmeticPurchase {
    BOUGHT,
    ALREADY_OWNED,
    TOO_FEW_MCOINS
}
