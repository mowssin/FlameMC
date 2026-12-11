package com.minecraft.engine.bukkit;

import com.minecraft.engine.bukkit.network.NetworkService;
import com.minecraft.engine.bukkit.profile.ProfileService;
import com.minecraft.engine.bukkit.rank.RankService;
import com.minecraft.engine.bukkit.command.AccountCommands;
import org.bukkit.plugin.java.JavaPlugin;

public final class Engine extends JavaPlugin {
    private NetworkService network;
    private ProfileService profiles;
    private RankService ranks;
    private com.minecraft.engine.bukkit.statistic.StatisticsService statistics;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        statistics = new com.minecraft.engine.bukkit.statistic.StatisticsService(this);
        ranks = new RankService(statistics);
        profiles = new ProfileService(this);
        network = new NetworkService(this);
        network.enable();
        AccountCommands accountCommands = new AccountCommands(this);
        getCommand("acc").setExecutor(accountCommands);
        getCommand("acc").setTabCompleter(accountCommands);
        getCommand("tag").setExecutor(accountCommands);
        getCommand("tag").setTabCompleter(accountCommands);
        getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener(){
            @org.bukkit.event.EventHandler public void join(org.bukkit.event.player.PlayerJoinEvent e){statistics.join(e.getPlayer().getUniqueId(),e.getPlayer().getName(),ranks.get(e.getPlayer()).displayName().substring(0,2));}
            @org.bukkit.event.EventHandler public void quit(org.bukkit.event.player.PlayerQuitEvent e){statistics.quit(e.getPlayer().getUniqueId());}
        },this);
        for(org.bukkit.entity.Player p:getServer().getOnlinePlayers())statistics.join(p.getUniqueId(),p.getName(),ranks.get(p).displayName().substring(0,2));
        getCommand("ping").setExecutor((s,c,l,a)->{if(!(s instanceof org.bukkit.entity.Player)){s.sendMessage("§cDisponível apenas no jogo.");return true;}try{Object handle=s.getClass().getMethod("getHandle").invoke(s);s.sendMessage("§aSeu ping: §f"+handle.getClass().getField("ping").getInt(handle)+"ms");}catch(ReflectiveOperationException ex){s.sendMessage("§cPing indisponível.");}return true;});
        getCommand("tps").setExecutor((s,c,l,a)->{if(!s.hasPermission("flame.engine.tps")&&(!(s instanceof org.bukkit.entity.Player)||ranks.get((org.bukkit.entity.Player)s)!=com.minecraft.api.rank.Rank.ADMIN)){s.sendMessage("§cSem permissão.");return true;}try{Object server=getServer().getClass().getMethod("getServer").invoke(getServer());double[] recent=(double[])server.getClass().getField("recentTps").get(server);s.sendMessage(String.format(java.util.Locale.ROOT,"§aTPS: §f%.2f",Math.min(20,recent[0])));}catch(ReflectiveOperationException ex){s.sendMessage("§cTPS indisponível.");}return true;});
        getCommand("stats").setExecutor((s,c,l,a)->{s.sendMessage("§cEstatísticas disponíveis nos lobbies.");return true;});
    }

    @Override
    public void onDisable() {
        if (statistics != null) statistics.close();
        if (network != null) network.disable();
    }

    public NetworkService network() { return network; }
    public ProfileService profiles() { return profiles; }
    public RankService ranks() { return ranks; }
    public com.minecraft.engine.bukkit.statistic.StatisticsService statistics() { return statistics; }
}
