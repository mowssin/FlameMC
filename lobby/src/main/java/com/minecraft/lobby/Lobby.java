package com.minecraft.lobby;
import com.minecraft.engine.bukkit.Engine;
import com.minecraft.lobby.menu.MenuService;
import com.minecraft.lobby.player.LobbyListener;
import com.minecraft.lobby.scoreboard.Sidebar;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;
public final class Lobby extends JavaPlugin {
    private Engine engine; private MenuService menus; private Sidebar sidebar; private LobbyListener players;
    private com.minecraft.lobby.home.HomeService homes; private com.minecraft.lobby.tab.TabService tab; private com.minecraft.lobby.hologram.HgHolograms holograms; private com.minecraft.lobby.nms.LegacyPackets packets;
    @Override public void onEnable(){
        saveDefaultConfig();if(!new java.io.File(getDataFolder(),"menus.yml").exists())saveResource("menus.yml",false);engine=(Engine)getServer().getPluginManager().getPlugin("Engine");
        menus=new MenuService(this);sidebar=new Sidebar(this);players=new LobbyListener(this);
        homes=new com.minecraft.lobby.home.HomeService(this);homes.loadWorlds();
        try{packets=new com.minecraft.lobby.nms.LegacyPackets();}catch(ReflectiveOperationException e){getLogger().warning("Legacy TAB/hologram packets unavailable: "+e);}
        tab=new com.minecraft.lobby.tab.TabService(this);holograms=new com.minecraft.lobby.hologram.HgHolograms(this);
        getServer().getPluginManager().registerEvents(holograms,this);holograms.start();new com.minecraft.lobby.announcement.AnnouncementService(this).start();
        com.minecraft.lobby.command.LobbyCommands extra=new com.minecraft.lobby.command.LobbyCommands(this);for(String cmd:new String[]{"home","sethome","hgholo","hgstats"}){getCommand(cmd).setExecutor(extra);getCommand(cmd).setTabCompleter(extra);}
        getServer().getPluginManager().registerEvents(players,this);getServer().getPluginManager().registerEvents(menus,this);
        String[][] commands={{"lobby","lobbies"},{"games","games"},{"perfil","profile"},{"cosmeticos","cosmetics"}};
        for(String[] c:commands){final String target=c[1];getCommand(c[0]).setExecutor((sender,command,label,args)->{if(sender instanceof Player)menus.open((Player)sender,target);return true;});}
        getCommand("hg").setExecutor((s,c,l,a)->{if(s instanceof Player)homes.enter((Player)s,com.minecraft.api.home.Home.HARDCORE_GAMES);return true;});
        getCommand("spawn").setExecutor((s,c,l,a)->{if(s instanceof Player)homes.enter((Player)s,homes.local());return true;});
        engine.getCommand("stats").setExecutor((sender,command,label,args)->{if(sender instanceof Player)menus.open((Player)sender,"stats");else sender.sendMessage("Disponível apenas no jogo.");return true;});
        for(Player p:Bukkit.getOnlinePlayers())players.join(p,false);
        Bukkit.getScheduler().runTaskTimer(this,()->{for(Player p:Bukkit.getOnlinePlayers()){players.updateFlight(p);sidebar.update(p);tab.update(p);menus.refresh(p);}},20L,20L);
    }
    @Override public void onDisable(){if(holograms!=null)holograms.stop();if(sidebar!=null)for(Player p:Bukkit.getOnlinePlayers()){if(menus.owns(p))p.closeInventory();if(tab!=null)tab.remove(p);sidebar.remove(p);}if(players!=null)players.reset();if(engine!=null&&engine.getCommand("stats")!=null)engine.getCommand("stats").setExecutor((sender,command,label,args)->{sender.sendMessage("§cEstatísticas indisponíveis.");return true;});}
    public com.minecraft.lobby.home.HomeService homes(){return homes;} public com.minecraft.lobby.tab.TabService tab(){return tab;} public com.minecraft.lobby.hologram.HgHolograms holograms(){return holograms;} public com.minecraft.lobby.nms.LegacyPackets packets(){return packets;}
    public Engine engine(){return engine;} public MenuService menus(){return menus;} public Sidebar sidebar(){return sidebar;} public LobbyListener players(){return players;}
    public List<String> gameServers(String mode){return engine.network().gameServers(mode);}
    public String serverId(){return engine.network().id();}
    public com.minecraft.common.network.ServerRecord lobbyAt(int index){return engine.network().lobby(homes.local().id(),index);}
    public String bestLobby(com.minecraft.api.home.Home home){return engine.network().bestLobby(home.id());}
    public String playerCount(){if("local".equalsIgnoreCase(getConfig().getString("scoreboard.players","ALL")))return Integer.toString(Bukkit.getOnlinePlayers().size());Integer n=engine.network().totalPlayers();return n==null?"...":n.toString();}
}
