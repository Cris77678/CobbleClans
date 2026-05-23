package com.tuservidor.cobbleclans.model;

import lombok.Data;

import java.util.UUID;

@Data
public class ClanMember {

    private UUID     uuid;
    private String   name;
    private ClanRank rank;
    private long     joinedAt;
    private int      contribution; // mission contribution points

    public ClanMember() {}

    public ClanMember(UUID uuid, String name, ClanRank rank) {
        this.uuid         = uuid;
        this.name         = name;
        this.rank         = rank;
        this.joinedAt     = System.currentTimeMillis();
        this.contribution = 0;
    }

    public String formatted() {
        return rank.formatted() + " &7" + name;
    }
}
