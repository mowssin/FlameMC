package com.minecraft.api.game;
public enum GameMode {
    HG("hg", "Hardcore Games"), DUELS("duels", "Duels"), PVP("pvp", "PvP"), ACADEMY("academy", "Academy"), CLAN("clan", "Clan x Clan");
    private final String id, title;
    GameMode(String id, String title) { this.id=id; this.title=title; }
    public String id() { return id; }
    public String title() { return title; }
}
