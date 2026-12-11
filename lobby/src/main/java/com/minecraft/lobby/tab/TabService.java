package com.minecraft.lobby.tab;
import com.minecraft.api.tag.Tag;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;
import java.util.*;
public final class TabService {
    private final Lobby lobby;private final Set<UUID> sent=new HashSet<>();private boolean warned;private final Map<UUID,String> names=new HashMap<>();
    public TabService(Lobby lobby){this.lobby=lobby;}
    public void update(Player viewer){if(!sent.contains(viewer.getUniqueId())&&lobby.packets()!=null){try{lobby.packets().tab(viewer,MenuService.color(lobby.getConfig().getString("tab.header","\n&6&lFLAME\n")),MenuService.color("\n"+String.join("\n",lobby.getConfig().getStringList("tab.footer"))));sent.add(viewer.getUniqueId());}catch(ReflectiveOperationException e){if(!warned){warned=true;lobby.getLogger().warning("TAB packet unavailable: "+e);}}}
        Scoreboard board=viewer.getScoreboard();Set<String> present=new HashSet<>();for(Player p:Bukkit.getOnlinePlayers()){present.add(p.getName());int weight=lobby.engine().ranks().get(p).weight();String name=String.format(Locale.ROOT,"tab%03d",100-weight);Team t=board.getTeam(name);if(t==null)t=board.registerNewTeam(name);if(!t.hasEntry(p.getName()))t.addEntry(p.getName());
            // Rank-linked tags follow the functional rank; additional cosmetic tags need permission.
            com.minecraft.api.rank.Rank rank=lobby.engine().ranks().get(p);
            String selected=lobby.getConfig().getString("tab.selected-tags."+p.getUniqueId());
            Tag tag=Tag.byId(selected==null?rank.id():selected).orElse(Tag.MEMBRO);
            boolean rankTag=tag.id().equals(rank.id());
            if((tag.staffOnly()&&rank.type()!=com.minecraft.api.rank.RankType.STAFF)||(!tag.staffOnly()&&tag!=Tag.MEMBRO&&!rankTag&&!p.hasPermission("flame.tag."+tag.id())))tag=Tag.MEMBRO;
            String display=MenuService.color(tag.format(p.getName()));if(!display.equals(names.get(p.getUniqueId()))){try{p.setPlayerListName(display);names.put(p.getUniqueId(),display);}catch(IllegalArgumentException ex){p.setPlayerListName(p.getName());names.put(p.getUniqueId(),display);}}
        }for(Team t:board.getTeams())if(t.getName().startsWith("tab"))for(String entry:new HashSet<>(t.getEntries()))if(!present.contains(entry))t.removeEntry(entry);}
    public void remove(Player p){sent.remove(p.getUniqueId());names.remove(p.getUniqueId());p.setPlayerListName(p.getName());if(lobby.packets()!=null)try{lobby.packets().tab(p,"","");}catch(ReflectiveOperationException ignored){}}
}
