package com.minecraft.lobby.scoreboard;
import com.minecraft.api.home.Home;
import com.minecraft.api.statistic.*;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;
import java.util.*;
public final class Sidebar {
    private final Lobby lobby;private final Map<UUID,Board> boards=new HashMap<>();
    public Sidebar(Lobby lobby){this.lobby=lobby;}
    public void update(Player p){boolean hg=lobby.homes().get(p)==Home.HARDCORE_GAMES;Board b=boards.get(p.getUniqueId());if(b==null){b=new Board();boards.put(p.getUniqueId(),b);p.setScoreboard(b.board);}String website=lobby.getConfig().getString("scoreboard.website","&eflamemc.com.br");String[] lines;
        if(hg){HgStatistics mix=lobby.engine().statistics().get(p.getUniqueId(),p.getName(),HgMode.MIX),league=lobby.engine().statistics().get(p.getUniqueId(),p.getName(),HgMode.LEAGUE);boolean ready=lobby.engine().statistics().ready();Integer online=lobby.engine().network().total("hg");String players=online==null?"...":online.toString();lines=new String[]{"","&fRank: "+lobby.engine().profiles().rank(p),"","&eMix:"," &fWins: &a"+num(ready,mix.wins)," &fKills: &a"+num(ready,mix.kills),"","&eLeague:"," &fWins: &a"+num(ready,league.wins)," &fKills: &a"+num(ready,league.kills),"","&fCoins: &6"+num(ready,mix.coins+league.coins),"&fPlayers: &a"+players,"",website};}
        else{lines=new String[]{"","&fRank: "+lobby.engine().profiles().rank(p),"&fLobby: &7"+lobbyNumber(lobby.serverId()),"","&fPlayers: &a"+lobby.playerCount(),"",website};}
        b.update(hg?"&6&lHG":lobby.getConfig().getString("scoreboard.title","&6&lFLAME"),lines,hg?0:1);}
    private String lobbyNumber(String serverId){int split=serverId.lastIndexOf('-');if(split>=0&&split<serverId.length()-1){String suffix=serverId.substring(split+1);if(suffix.matches("[0-9]+"))try{return "#"+Integer.parseInt(suffix);}catch(NumberFormatException ignored){}}return "#1";}
    private String num(boolean ready,long n){return ready?Long.toString(n):"...";}
    public void remove(Player p){Board b=boards.remove(p.getUniqueId());if(b!=null&&p.getScoreboard()==b.board)p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());}
    private static final class Board {
        final Scoreboard board=Bukkit.getScoreboardManager().getNewScoreboard();final Objective objective;final Team[] teams=new Team[15];
        Board(){objective=board.registerNewObjective("flame","dummy");objective.setDisplaySlot(DisplaySlot.SIDEBAR);for(int i=0;i<teams.length;i++){teams[i]=board.registerNewTeam("line"+i);teams[i].addEntry(entry(i));}}
        String entry(int i){return "§"+Integer.toHexString(i)+"§r";}
        void update(String title,String[] lines,int bottom){String t=MenuService.color(title);if(!t.equals(objective.getDisplayName()))objective.setDisplayName(t);for(int i=0;i<teams.length;i++){String e=entry(i);if(i>=lines.length){if(objective.getScore(e).isScoreSet())board.resetScores(e);continue;}int score=lines.length-1-i+bottom;if(!objective.getScore(e).isScoreSet()||objective.getScore(e).getScore()!=score)objective.getScore(e).setScore(score);line(i,MenuService.color(lines[i]));}}
        void line(int i,String value){String prefix=value,suffix="";if(value.length()>16){int split=16;if(value.charAt(split-1)=='§')split--;prefix=value.substring(0,split);String colors=ChatColor.getLastColors(prefix);suffix=(colors.isEmpty()?"§r":colors)+value.substring(split);if(suffix.length()>16){suffix=suffix.substring(0,16);if(suffix.endsWith("§"))suffix=suffix.substring(0,15);}}Team t=teams[i];if(!prefix.equals(t.getPrefix()))t.setPrefix(prefix);if(!suffix.equals(t.getSuffix()))t.setSuffix(suffix);}
    }
}
