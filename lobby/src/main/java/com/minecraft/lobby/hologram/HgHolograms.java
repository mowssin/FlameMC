package com.minecraft.lobby.hologram;
import com.minecraft.api.home.Home;
import com.minecraft.api.statistic.*;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.block.Action;
import java.util.*;
public final class HgHolograms implements Listener {
    private static final String ANCHOR="FlameMC-HG-Anchor";
    private final Lobby lobby;private final Map<String,Location> locations=new LinkedHashMap<>();private final Map<UUID,String> anchors=new HashMap<>();private final Map<UUID,Map<String,Integer>> pages=new HashMap<>();private final Map<UUID,Map<String,View>> views=new HashMap<>();private final Map<UUID,Long> lastClick=new HashMap<>();private boolean warned;
    public HgHolograms(Lobby lobby){this.lobby=lobby;}
    public void start(){for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())removeStale(e);for(String key:new String[]{"wins","ranking","kills","mode"}){Location l=read(key);if(l!=null)install(key,l);}Bukkit.getScheduler().runTaskTimer(lobby,()->{for(Player p:Bukkit.getOnlinePlayers())update(p);},20L,20L);}
    private void removeStale(Entity e){if(e instanceof ArmorStand&&ANCHOR.equals(e.getCustomName())&&!anchors.containsKey(e.getUniqueId()))e.remove();}
    @EventHandler public void chunk(ChunkLoadEvent e){for(Entity entity:e.getChunk().getEntities())removeStale(entity);}
    private Location read(String key){String path="hg.holograms."+key+".";World w=Bukkit.getWorld(lobby.getConfig().getString(path+"world",""));if(w==null)return null;return new Location(w,lobby.getConfig().getDouble(path+"x"),lobby.getConfig().getDouble(path+"y"),lobby.getConfig().getDouble(path+"z"));}
    public boolean valid(String key){return Arrays.asList("wins","ranking","kills","mode").contains(key);}
    public void set(String key,Location l){String path="hg.holograms."+key+".";lobby.getConfig().set(path+"world",l.getWorld().getName());lobby.getConfig().set(path+"x",l.getX());lobby.getConfig().set(path+"y",l.getY());lobby.getConfig().set(path+"z",l.getZ());lobby.saveConfig();install(key,l);for(Player p:Bukkit.getOnlinePlayers())clear(p);}
    private void install(String key,Location l){removeAnchor(key);locations.put(key,l.clone());if(lobby.packets()==null)return;ArmorStand a=l.getWorld().spawn(l.clone().subtract(0,0.15,0),ArmorStand.class);a.setCustomName(ANCHOR);a.setCustomNameVisible(false);a.setVisible(false);a.setGravity(false);a.setBasePlate(false);anchors.put(a.getUniqueId(),key);}
    private void removeAnchor(String key){for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())if(key.equals(anchors.get(e.getUniqueId()))){anchors.remove(e.getUniqueId());e.remove();}anchors.values().removeIf(key::equals);}
    private int page(Player p,String key){return pages.computeIfAbsent(p.getUniqueId(),u->new HashMap<>()).getOrDefault(key,0);}
    private void click(Player p,String key){if(lobby.homes().get(p)!=Home.HARDCORE_GAMES)return;long now=System.currentTimeMillis();if(now-lastClick.getOrDefault(p.getUniqueId(),0L)<350)return;lastClick.put(p.getUniqueId(),now);
        if(key.equals("mode")){lobby.homes().toggleMode(p);pages.remove(p.getUniqueId());}else{LeaderboardType type=LeaderboardType.valueOf(key.toUpperCase(Locale.ROOT));pages.computeIfAbsent(p.getUniqueId(),u->new HashMap<>()).put(key,(page(p,key)+1)%type.pages());}update(p);}
    @EventHandler public void interact(PlayerInteractEntityEvent e){String key=anchors.get(e.getRightClicked().getUniqueId());if(key!=null){e.setCancelled(true);click(e.getPlayer(),key);}}
    @EventHandler public void manipulate(org.bukkit.event.player.PlayerArmorStandManipulateEvent e){if(anchors.containsKey(e.getRightClicked().getUniqueId()))e.setCancelled(true);}
    @EventHandler public void hit(EntityDamageByEntityEvent e){String key=anchors.get(e.getEntity().getUniqueId());if(key!=null){e.setCancelled(true);if(e.getDamager() instanceof Player)click((Player)e.getDamager(),key);}}
    public String nearAnchor(Player p,org.bukkit.block.Block block){if(block==null||lobby.homes().get(p)!=Home.HARDCORE_GAMES)return null;Location b=block.getLocation().add(.5,.5,.5);String closest=null;double distance=2.25;for(Map.Entry<String,Location> entry:locations.entrySet()){Location l=entry.getValue();if(!l.getWorld().equals(b.getWorld()))continue;double d=l.distanceSquared(b);if(d<distance){closest=entry.getKey();distance=d;}}return closest;}
    @EventHandler public void block(PlayerInteractEvent e){if(e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;String closest=nearAnchor(e.getPlayer(),e.getClickedBlock());if(closest!=null){e.setCancelled(true);click(e.getPlayer(),closest);}}
    private List<String> lines(Player p,String key){HgMode mode=lobby.homes().mode(p);if(key.equals("mode"))return Arrays.asList("&b&lSELECIONAR MODO","",(mode==HgMode.MIX?"&a":"&7")+"HG Mix",(mode==HgMode.LEAGUE?"&a":"&7")+"League","","&eClique para alterar!");
        LeaderboardType type=LeaderboardType.valueOf(key.toUpperCase(Locale.ROOT));int page=page(p,key);String title=type==LeaderboardType.WINS?"HG WINS MENSAL":type==LeaderboardType.KILLS?"HG KILLS MENSAL":"HG RANKING";List<String> result=new ArrayList<>();result.add("&b&lTOP "+type.limit()+" &e&l"+title+" &7("+(page+1)+"/"+type.pages()+")");List<HgStatistics> list=lobby.engine().statistics().leaderboard(type,mode);for(int i=0;i<10;i++){int n=page*10+i;if(n>=list.size()){result.add("&e"+(n+1)+". &7-");continue;}HgStatistics s=list.get(n);String value=type==LeaderboardType.RANKING?"&7Exp: &e"+compact(s.experience):"&e"+type.value(s);result.add("&e"+(n+1)+". "+s.color+s.name+" &7- "+value);}result.add("&6&lClique para ver mais!");return result;}
    private String compact(long n){return n>=1000000?String.format(Locale.ROOT,"%.1fm",n/1000000.0):n>=1000?String.format(Locale.ROOT,"%.1fk",n/1000.0):Long.toString(n);}
    public void update(Player p){if(lobby.packets()==null)return;if(lobby.homes().get(p)!=Home.HARDCORE_GAMES){clear(p);return;}Map<String,View> map=views.computeIfAbsent(p.getUniqueId(),u->new HashMap<>());for(Map.Entry<String,Location> entry:locations.entrySet()){String key=entry.getKey();Location l=entry.getValue();View old=map.get(key);if(!p.getWorld().equals(l.getWorld())||p.getLocation().distanceSquared(l)>1600){if(old!=null){destroy(p,old);map.remove(key);}continue;}List<String> text=lines(p,key);if(old!=null&&old.text.equals(text))continue;if(old!=null)destroy(p,old);List<Integer> ids=new ArrayList<>();try{for(int i=0;i<text.size();i++){if(text.get(i).isEmpty())continue;Location pos=l.clone().add(0,(text.size()-1-i)*.25,0);ids.add(lobby.packets().line(p,pos,MenuService.color(text.get(i))));}map.put(key,new View(text,ids));}catch(ReflectiveOperationException e){destroy(p,new View(text,ids));map.remove(key);if(!warned){warned=true;lobby.getLogger().warning("HG hologram packet unavailable: "+e);}}}}
    private void destroy(Player p,View view){if(lobby.packets()==null)return;try{lobby.packets().destroy(p,view.ids.stream().mapToInt(Integer::intValue).toArray());}catch(ReflectiveOperationException ignored){}}
    public void clear(Player p){Map<String,View> old=views.remove(p.getUniqueId());if(old!=null)for(View view:old.values())destroy(p,view);}
    @EventHandler public void changeWorld(org.bukkit.event.player.PlayerChangedWorldEvent e){clear(e.getPlayer());}
    public void quit(Player p){clear(p);pages.remove(p.getUniqueId());lastClick.remove(p.getUniqueId());}
    public void stop(){for(Player p:Bukkit.getOnlinePlayers())clear(p);for(String key:new ArrayList<>(locations.keySet()))removeAnchor(key);locations.clear();pages.clear();lastClick.clear();}
    private static final class View{final List<String> text;final List<Integer> ids;View(List<String> text,List<Integer> ids){this.text=text;this.ids=ids;}}
}
