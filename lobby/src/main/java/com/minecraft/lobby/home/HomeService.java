package com.minecraft.lobby.home;
import com.minecraft.api.home.Home;
import com.minecraft.api.statistic.HgMode;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;
public final class HomeService {
    private final Lobby lobby;private final Map<UUID,Home> active=new HashMap<>();private final Map<UUID,HgMode> modes=new HashMap<>();
    public HomeService(Lobby lobby){this.lobby=lobby;}
    public Home get(Player p){return active.getOrDefault(p.getUniqueId(),local());}
    public Home local(){return Home.byId(lobby.getConfig().getString("home","main")).orElseThrow(()->new IllegalArgumentException("Invalid lobby home"));}
    public HgMode mode(Player p){return modes.getOrDefault(p.getUniqueId(),HgMode.MIX);}
    public void toggleMode(Player p){modes.put(p.getUniqueId(),mode(p).next());}
    public Location spawn(Home home){String path="homes."+home.id()+".";String name=lobby.getConfig().getString(path+"world","");
        if(home==Home.MAIN){World world=name.isEmpty()?(Bukkit.getWorlds().isEmpty()?null:Bukkit.getWorlds().get(0)):Bukkit.getWorld(name);return world==null?null:new Location(world,0.5,60.0,0.5,0.0f,0.0f);}
        if(name.isEmpty()){List<World> worlds=Bukkit.getWorlds();return home==local()&&!worlds.isEmpty()?worlds.get(0).getSpawnLocation():null;}
        World world=Bukkit.getWorld(name);if(world==null)return null;
        if(!lobby.getConfig().contains(path+"x"))return world.getSpawnLocation();
        double x=lobby.getConfig().getDouble(path+"x"),y=lobby.getConfig().getDouble(path+"y"),z=lobby.getConfig().getDouble(path+"z");
        float yaw=(float)lobby.getConfig().getDouble(path+"yaw"),pitch=(float)lobby.getConfig().getDouble(path+"pitch");
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Float.isFinite(yaw)||!Float.isFinite(pitch))return world.getSpawnLocation();
        return new Location(world,x,y,z,yaw,pitch);}
    public void loadWorlds(){for(Home home:Collections.singleton(local())){String name=lobby.getConfig().getString("homes."+home.id()+".world","");if(name.isEmpty()||Bukkit.getWorld(name)!=null)continue;
        java.io.File folder=new java.io.File(Bukkit.getWorldContainer(),name);if(!name.matches("[A-Za-z0-9_.-]+")||name.equals(".")||name.equals("..")||!new java.io.File(folder,"level.dat").isFile()){lobby.getLogger().warning("Home world missing: "+name);continue;}Bukkit.createWorld(new WorldCreator(name));}}
    public boolean enter(Player p,Home home){if(home!=local()){String target=lobby.bestLobby(home);if(target==null){p.sendMessage(MenuService.color("&cEste lobby ainda não está disponível."));return false;}p.closeInventory();lobby.engine().network().connect(p,target);return true;}Location dest=spawn(home);if(dest==null){p.sendMessage(MenuService.color("&cEste lobby ainda não está disponível."));return false;}
        if(!p.teleport(dest))return false;active.put(p.getUniqueId(),home);p.closeInventory();lobby.menus().hotbar(p);lobby.players().syncVisibility();lobby.sidebar().update(p);lobby.tab().update(p);lobby.holograms().clear(p);return true;}
    public int count(Home home){int n=0;for(Player p:Bukkit.getOnlinePlayers())if(get(p)==home)n++;return n;}
    public void setSpawn(Home home,Location l){if(home==Home.MAIN)throw new IllegalArgumentException("Main spawn is fixed");if(home!=local())throw new IllegalArgumentException("Configure o spawn no servidor correspondente");String path="homes."+home.id()+".";lobby.getConfig().set(path+"world",l.getWorld().getName());lobby.getConfig().set(path+"x",l.getX());lobby.getConfig().set(path+"y",l.getY());lobby.getConfig().set(path+"z",l.getZ());lobby.getConfig().set(path+"yaw",l.getYaw());lobby.getConfig().set(path+"pitch",l.getPitch());lobby.saveConfig();}
    public void remove(Player p){active.remove(p.getUniqueId());modes.remove(p.getUniqueId());}
}
