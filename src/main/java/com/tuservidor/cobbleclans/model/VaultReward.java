package com.tuservidor.cobbleclans.model;

import lombok.Data;

@Data
public class VaultReward {

    private int    coins;
    private int    tickets;
    private int    shards;
    private int    rareCandies;
    private String specialItem; // item name or empty

    public VaultReward() {}

    public VaultReward(int coins, int tickets, int shards, int rareCandies, String specialItem) {
        this.coins       = coins;
        this.tickets     = tickets;
        this.shards      = shards;
        this.rareCandies = rareCandies;
        this.specialItem = specialItem;
    }

    public boolean isEmpty() {
        return coins == 0 && tickets == 0 && shards == 0 && rareCandies == 0
            && (specialItem == null || specialItem.isBlank());
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        if (coins > 0)       sb.append("&6").append(coins).append(" monedas &8| ");
        if (tickets > 0)     sb.append("&b").append(tickets).append(" tickets &8| ");
        if (shards > 0)      sb.append("&d").append(shards).append(" shards &8| ");
        if (rareCandies > 0) sb.append("&e").append(rareCandies).append(" rare candies &8| ");
        if (specialItem != null && !specialItem.isBlank())
            sb.append("&a").append(specialItem).append(" &8| ");
        String s = sb.toString();
        return s.endsWith(" &8| ") ? s.substring(0, s.length() - 5) : s;
    }

    /** Merge another reward into this one (used when vault fills). */
    public void add(VaultReward other) {
        this.coins       += other.coins;
        this.tickets     += other.tickets;
        this.shards      += other.shards;
        this.rareCandies += other.rareCandies;
        if (this.specialItem == null || this.specialItem.isBlank())
            this.specialItem = other.specialItem;
    }

    /** Take a percentage of this vault (for war stealing). Returns the stolen portion. */
    public VaultReward takePercent(double pct) {
        VaultReward stolen = new VaultReward();
        stolen.coins       = (int)(this.coins       * pct); this.coins       -= stolen.coins;
        stolen.tickets     = (int)(this.tickets     * pct); this.tickets     -= stolen.tickets;
        stolen.shards      = (int)(this.shards      * pct); this.shards      -= stolen.shards;
        stolen.rareCandies = (int)(this.rareCandies * pct); this.rareCandies -= stolen.rareCandies;
        return stolen;
    }
}
