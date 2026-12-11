package com.minecraft.api.home;
import java.util.*;
public enum Home {
    MAIN("main", "Main"), HARDCORE_GAMES("hardcore-games", "Hardcore Games"),
    DUELS("duels", "Duels"), PVP("pvp", "PvP"), ACADEMY("academy", "Academy"), CLAN("clan-x-clan", "Clan x Clan");
    private final String id, title;
    Home(String id,String title){this.id=id;this.title=title;}
    public String id(){return id;} public String title(){return title;}
    public static Optional<Home> byId(String id){return Arrays.stream(values()).filter(h->h.id.equalsIgnoreCase(id)).findFirst();}
    public static Optional<Home> forGame(String id){return byId("hg".equals(id)?"hardcore-games":"clan".equals(id)?"clan-x-clan":id);}
}
