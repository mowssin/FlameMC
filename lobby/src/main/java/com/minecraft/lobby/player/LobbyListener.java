package com.minecraft.lobby.player;
import com.minecraft.lobby.Lobby;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import java.util.*;
import com.minecraft.api.rank.Rank;
import com.minecraft.api.rank.RankHierarchy;
import com.minecraft.api.rank.RankType;
import com.minecraft.api.tag.Tag;
import com.minecraft.lobby.menu.MenuService;
public final class LobbyListener implements Listener {
    private final Lobby lobby;private final Set<UUID> hidden=new HashSet<>();private final Map<UUID,Long> toggled=new HashMap<>();
    public LobbyListener(Lobby lobby){this.lobby=lobby;}
    public boolean visible(Player p){return !hidden.contains(p.getUniqueId());}
    public void join(Player p,boolean teleport){p.setGameMode(GameMode.ADVENTURE);p.setFoodLevel(20);p.setHealth(p.getMaxHealth());updateFlight(p);if(!lobby.homes().enter(p,lobby.homes().local())){lobby.menus().hotbar(p);lobby.sidebar().update(p);syncVisibility();}}
    public void updateFlight(Player p){boolean allowed=lobby.engine().ranks().get(p)!=com.minecraft.api.rank.Rank.MEMBRO;if(p.getAllowFlight()!=allowed)p.setAllowFlight(allowed);if(!allowed&&p.isFlying())p.setFlying(false);}
    public void syncVisibility(){for(Player viewer:Bukkit.getOnlinePlayers())for(Player target:Bukkit.getOnlinePlayers()){if(viewer.equals(target))continue;if(visible(viewer)&&lobby.homes().get(viewer)==lobby.homes().get(target))viewer.showPlayer(target);else viewer.hidePlayer(target);}}
    private void toggle(Player p){long now=System.currentTimeMillis();Long last=toggled.get(p.getUniqueId());if(last!=null&&now-last<500)return;toggled.put(p.getUniqueId(),now);if(!hidden.add(p.getUniqueId()))hidden.remove(p.getUniqueId());syncVisibility();p.getInventory().setItem(7,lobby.menus().hotbarItem(p,7));}
    @EventHandler public void joinEvent(PlayerJoinEvent e){
        Player player=e.getPlayer();
        e.setJoinMessage(null);
        join(player,true);
        showWelcome(player);
        announceRankedJoin(player);
    }
    private void showWelcome(Player player){
        String title=MenuService.color(lobby.getConfig().getString("join.title","&6&lFLAME"));
        String subtitle=MenuService.color(lobby.getConfig().getString("join.subtitle","&eSeja bem-vindo(a)!"));
        if(lobby.packets()!=null){try{lobby.packets().title(player,title,subtitle);}catch(ReflectiveOperationException exception){lobby.getLogger().warning("Welcome title unavailable: "+exception.getMessage());}}
        player.playSound(player.getLocation(),Sound.LEVEL_UP,1.0f,1.0f);
    }
    private void announceRankedJoin(Player player){
        Rank initial=lobby.engine().ranks().get(player);
        if(RankHierarchy.isAtLeast(initial,RankType.VIP)){broadcastRankedJoin(player,initial);return;}
        lobby.engine().statistics().findAccount(player.getUniqueId()).whenComplete((account,error)->{
            if(error!=null)return;
            try{Bukkit.getScheduler().runTask(lobby,()->{
                    if(!player.isOnline())return;
                    Rank rank=lobby.engine().ranks().get(player);
                    if(RankHierarchy.isAtLeast(rank,RankType.VIP))broadcastRankedJoin(player,rank);
                });
            }catch(org.bukkit.plugin.IllegalPluginAccessException ignored){}
        });
    }
    private void broadcastRankedJoin(Player player,Rank rank){
        Tag tag=Tag.byId(rank.id()).orElse(Tag.MEMBRO);
        String message=MenuService.color(tag.prefix()+player.getName()+" &6entrou neste lobby!");
        Bukkit.broadcastMessage(message);
    }
    @EventHandler public void quit(PlayerQuitEvent e){Player p=e.getPlayer();lobby.holograms().quit(p);lobby.tab().remove(p);lobby.homes().remove(p);lobby.sidebar().remove(p);hidden.remove(p.getUniqueId());toggled.remove(p.getUniqueId());}
    @EventHandler public void interact(PlayerInteractEvent e){Player p=e.getPlayer();int slot=p.getInventory().getHeldItemSlot();if(protect())e.setCancelled(true);if(e.getAction()==Action.RIGHT_CLICK_BLOCK&&lobby.holograms().nearAnchor(p,e.getClickedBlock())!=null)return;if(e.getAction()!=Action.RIGHT_CLICK_AIR&&e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;switch(slot){case 0:e.setCancelled(true);lobby.menus().open(p,"games");break;case 1:e.setCancelled(true);lobby.menus().open(p,"profile");break;case 4:e.setCancelled(true);lobby.menus().open(p,"cosmetics");break;case 7:e.setCancelled(true);toggle(p);break;case 8:e.setCancelled(true);lobby.menus().open(p,"lobbies");break;default:break;}}
    private boolean protect(){return lobby.getConfig().getBoolean("protect-lobby",true);}
    @EventHandler public void drop(PlayerDropItemEvent e){if(protect())e.setCancelled(true);}
    @EventHandler public void pickup(PlayerPickupItemEvent e){if(protect())e.setCancelled(true);}
    @EventHandler public void place(BlockPlaceEvent e){if(protect())e.setCancelled(true);}
    @EventHandler public void breakBlock(BlockBreakEvent e){if(protect())e.setCancelled(true);}
    @EventHandler public void damage(EntityDamageEvent e){if(!(e.getEntity() instanceof Player))return;if(e.getCause()==EntityDamageEvent.DamageCause.FALL){e.setCancelled(true);return;}if(protect()){e.setCancelled(true);if(e.getCause()==EntityDamageEvent.DamageCause.VOID){Player p=(Player)e.getEntity();Location spawn=lobby.homes().spawn(lobby.homes().get(p));if(spawn!=null)p.teleport(spawn);}}}
    @EventHandler public void hunger(FoodLevelChangeEvent e){if(protect()&&e.getEntity() instanceof Player)e.setCancelled(true);}
    @EventHandler public void inventory(InventoryClickEvent e){if(protect()&&e.getWhoClicked() instanceof Player)e.setCancelled(true);}
    @EventHandler public void drag(InventoryDragEvent e){if(protect()&&e.getWhoClicked() instanceof Player)e.setCancelled(true);}
    @EventHandler public void entity(PlayerInteractEntityEvent e){if(protect())e.setCancelled(true);}
    public void reset(){for(Player p:Bukkit.getOnlinePlayers())for(Player other:Bukkit.getOnlinePlayers())if(!p.equals(other))p.showPlayer(other);hidden.clear();toggled.clear();}
}
