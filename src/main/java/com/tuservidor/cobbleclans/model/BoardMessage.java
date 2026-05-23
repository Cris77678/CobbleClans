package com.tuservidor.cobbleclans.model;

import lombok.Data;

import java.util.UUID;

@Data
public class BoardMessage {

    public enum Priority { PINNED, HIGH, NORMAL, LOW }
    public enum Type     { ANNOUNCEMENT, REMINDER, STRATEGY, TASK, ALERT }

    private UUID     id;
    private String   authorName;
    private String   content;
    private Priority priority;
    private Type     type;
    private long     createdAt;
    private long     expiresAt; // 0 = never (pinned)
    private boolean  pinned;

    public BoardMessage() {}

    public BoardMessage(String authorName, String content, Priority priority, Type type, long ttlMs) {
        this.id         = UUID.randomUUID();
        this.authorName = authorName;
        this.content    = content;
        this.priority   = priority;
        this.type       = type;
        this.createdAt  = System.currentTimeMillis();
        this.pinned     = priority == Priority.PINNED;
        this.expiresAt  = pinned ? 0 : (System.currentTimeMillis() + ttlMs);
    }

    public boolean isExpired() {
        if (pinned || expiresAt == 0) return false;
        return System.currentTimeMillis() > expiresAt;
    }

    public String typeColor() {
        return switch (type) {
            case ANNOUNCEMENT -> "&6";
            case REMINDER     -> "&e";
            case STRATEGY     -> "&b";
            case TASK         -> "&a";
            case ALERT        -> "&c";
        };
    }
}
