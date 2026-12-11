package com.minecraft.lobby.announcement;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;
public final class AnnouncementService {
    private final Lobby lobby;private int index;
    public AnnouncementService(Lobby lobby){this.lobby=lobby;}
    public void start(){long period=Math.max(5,lobby.getConfig().getLong("announcements.interval-seconds",120))*20L;Bukkit.getScheduler().runTaskTimer(lobby,this::broadcast,period,period);}
    private void broadcast(){List<String> messages=lobby.getConfig().getStringList("announcements.messages");if(!lobby.getConfig().getBoolean("announcements.enabled",true)||messages.isEmpty())return;String message=MenuService.color("&6&lFLAME &7» &e"+messages.get(index++%messages.size()));for(Player p:Bukkit.getOnlinePlayers())p.sendMessage(message);}
}
