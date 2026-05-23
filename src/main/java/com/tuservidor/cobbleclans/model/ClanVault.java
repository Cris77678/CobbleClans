package com.tuservidor.cobbleclans.model;

import lombok.Data;

@Data
public class ClanVault {

    private VaultReward contents;
    private long        weekStarted;
    private long        lastStolenAt; // timestamp of last vault raid
    private int         weekFillPercent; // 0-100 for ranking score

    public ClanVault() {
        this.contents       = new VaultReward();
        this.weekStarted    = System.currentTimeMillis();
        this.lastStolenAt   = 0;
        this.weekFillPercent = 0;
    }

    public void addReward(VaultReward reward) {
        contents.add(reward);
    }

    public boolean canBeStolen(long cooldownMs) {
        if (lastStolenAt == 0) return true;
        return System.currentTimeMillis() - lastStolenAt > cooldownMs;
    }

    /** Steal pct (e.g. 0.25) from this vault. Returns stolen portion. */
    public VaultReward steal(double pct) {
        lastStolenAt = System.currentTimeMillis();
        return contents.takePercent(pct);
    }

    public void resetWeekly() {
        contents       = new VaultReward();
        weekStarted    = System.currentTimeMillis();
        weekFillPercent = 0;
    }
}
