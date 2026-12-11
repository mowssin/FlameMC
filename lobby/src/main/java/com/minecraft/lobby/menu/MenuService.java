package com.minecraft.lobby.menu;
import com.minecraft.common.network.ServerRecord;
import com.minecraft.lobby.Lobby;
import com.minecraft.api.profile.Profile;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
public final class MenuService implements Listener {
    private final Lobby lobby; private final YamlConfiguration layouts; private final Set<String> warnedConfigs=new HashSet<>();
    public MenuService(Lobby lobby){this.lobby=lobby;layouts=YamlConfiguration.loadConfiguration(new File(lobby.getDataFolder(),"menus.yml"));}
    public static String color(String s){return ChatColor.translateAlternateColorCodes('&',s);}
    private String date(long time){SimpleDateFormat f=new SimpleDateFormat("dd/MM/yyyy HH:mm:ss",Locale.ROOT);f.setTimeZone(TimeZone.getTimeZone(lobby.getConfig().getString("profile-timezone","America/Sao_Paulo")));return f.format(new Date(time));}
    public void open(Player p,String menu){ConfigurationSection section=layouts.getConfigurationSection("menus."+menu);if(section==null)return;int size=section.getInt("size",27);if(size<9||size>54||size%9!=0){warnOnce("menus."+menu+".size","Invalid inventory size for menu '"+menu+"'; expected 9-54 slots in multiples of 9.");return;}Holder holder=new Holder(menu,p.getUniqueId());holder.inventory=Bukkit.createInventory(holder,size,color(section.getString("title","&6Flame")));fill(p,holder);p.openInventory(holder.inventory);}
    public boolean owns(Player p){return p.getOpenInventory().getTopInventory().getHolder() instanceof Holder;}
    public void refresh(Player p){Inventory inv=p.getOpenInventory().getTopInventory();if(inv.getHolder() instanceof Holder){Holder h=(Holder)inv.getHolder();if(h.viewer.equals(p.getUniqueId())&&(h.menu.equals("games")||h.menu.equals("lobbies")||h.menu.equals("profile")||h.menu.startsWith("stats")))fill(p,h);}}
    private void fill(Player p,Holder h){ConfigurationSection items=layouts.getConfigurationSection("menus."+h.menu+".items");if(items==null)return;for(String key:items.getKeys(false)){int slot;try{slot=Integer.parseInt(key);}catch(NumberFormatException exception){continue;}ConfigurationSection item=items.getConfigurationSection(key);if(item==null||slot<0||slot>=h.inventory.getSize())continue;Map<String,String> vars=new HashMap<>();String action=item.getString("action","");Short damage=null;
        if(action.startsWith("game:")){Integer n=lobby.engine().network().total(action.substring(5));vars.put("count",n==null?"...":n.toString());}
        if(action.startsWith("lobby:")){Integer index=lobbyIndex(action);ServerRecord record=index==null?null:lobby.lobbyAt(index);if(record==null){h.inventory.clear(slot);continue;}boolean current=record.id().equals(lobby.serverId());int count=current?Bukkit.getOnlinePlayers().size():record.players();vars.put("count",Integer.toString(count));vars.put("capacity",Integer.toString(record.capacity()));damage=(short)(current?5:7);}
        if(h.menu.equals("profile")&&slot==13){Profile profile=lobby.engine().profiles().get(p);vars.put("rank",profile.rank().displayName());vars.put("first",date(profile.firstLogin()));vars.put("last",date(profile.lastLogin()));}
        for(String line:item.getStringList("lore")){java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("\\{stat:([a-z0-9/-]+):([a-z_]+)\\}").matcher(line);while(matcher.find())vars.put("stat:"+matcher.group(1)+":"+matcher.group(2),lobby.engine().statistics().value(p.getUniqueId(),matcher.group(1),matcher.group(2)));}
        ItemStack next=make(p,item,vars,damage,null);if(!next.equals(h.inventory.getItem(slot)))h.inventory.setItem(slot,next);
    }}
    public void hotbar(Player p){p.getInventory().clear();p.getInventory().setArmorContents(new ItemStack[4]);for(int slot:new int[]{0,1,4,7,8})p.getInventory().setItem(slot,hotbarItem(p,slot));p.getInventory().setHeldItemSlot(0);}
    public ItemStack hotbarItem(Player p,int slot){ConfigurationSection s=layouts.getConfigurationSection("hotbar."+slot);boolean off=slot==7&&!lobby.players().visible(p);return make(p,s,Collections.emptyMap(),off?(short)8:null,off?"&fPlayers: &cOFF":null);}
    private String replace(String line,Map<String,String> vars){for(Map.Entry<String,String> e:vars.entrySet())line=line.replace("{"+e.getKey()+"}",e.getValue());return color(line);}
    private ItemStack make(Player p,ConfigurationSection s,Map<String,String> vars,Short damage,String name){
        if(s==null){warnOnce("missing-item","A hotbar or menu item configuration is missing.");return new ItemStack(Material.BARRIER);}
        String materialName=s.getString("material","");Material material=Material.matchMaterial(materialName);
        if(material==null){warnOnce("material:"+materialName,"Invalid menu material '"+materialName+"'; showing a barrier instead.");return new ItemStack(Material.BARRIER);}
        int amount=s.getInt("amount",1);if(amount<1||amount>material.getMaxStackSize()){warnOnce("amount:"+materialName+":"+amount,"Invalid stack amount for menu material '"+materialName+"'; showing a barrier instead.");return new ItemStack(Material.BARRIER);}
        ItemStack stack=new ItemStack(material,amount,damage==null?(short)s.getInt("damage"):damage);ItemMeta meta=stack.getItemMeta();if(meta==null)return new ItemStack(Material.BARRIER);
        String display=name==null?s.getString("name",""):name;meta.setDisplayName(replace(display,vars));List<String> lore=new ArrayList<>();for(String line:s.getStringList("lore"))lore.add(replace(line,vars));if(!lore.isEmpty())meta.setLore(lore);
        if(s.getBoolean("glowing")){meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY,1,true);meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);}if(s.getInt("hideFlags")==63)meta.addItemFlags(ItemFlag.values());if(meta instanceof SkullMeta&&"self".equals(s.getString("owner")))((SkullMeta)meta).setOwner(p.getName());stack.setItemMeta(meta);return stack;
    }
    private void warnOnce(String key,String message){if(warnedConfigs.add(key))lobby.getLogger().warning(message);}
    @EventHandler public void click(InventoryClickEvent e){Inventory top=e.getView().getTopInventory();if(!(top.getHolder() instanceof Holder))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player)||e.getRawSlot()<0||e.getRawSlot()>=top.getSize())return;Player p=(Player)e.getWhoClicked();Holder h=(Holder)top.getHolder();if(!h.viewer.equals(p.getUniqueId()))return;String action=layouts.getString("menus."+h.menu+".items."+e.getRawSlot()+".action","");if(action.startsWith("menu:")){String next=action.substring(5);Bukkit.getScheduler().runTask(lobby,()->{if(p.isOnline())open(p,next);});}else if(action.startsWith("game:")){com.minecraft.api.home.Home home=com.minecraft.api.home.Home.forGame(action.substring(5)).orElse(null);if(home==null)return;Bukkit.getScheduler().runTask(lobby,()->{if(p.isOnline())lobby.homes().enter(p,home);});}else if(action.startsWith("lobby:")){Integer index=lobbyIndex(action);ServerRecord record=index==null?null:lobby.lobbyAt(index);if(record==null){p.sendMessage(color("&cLobby indisponível."));return;}if(record.id().equals(lobby.serverId())){Bukkit.getScheduler().runTask(lobby,p::closeInventory);return;}if(record.capacity()>0&&record.players()>=record.capacity()){p.sendMessage(color("&cEste lobby está cheio."));return;}transfer(p,record.id());}else if(action.startsWith("pending:")){p.sendMessage(color("&eEste menu ainda está em desenvolvimento."));}}
    private static Integer lobbyIndex(String action){try{return Integer.parseInt(action.substring(6));}catch(NumberFormatException exception){return null;}}
    private void transfer(Player p,String server){Bukkit.getScheduler().runTask(lobby,()->{if(p.isOnline()){p.closeInventory();lobby.engine().network().connect(p,server);}});}
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
    private static final class Holder implements InventoryHolder {final String menu;final UUID viewer;Inventory inventory;Holder(String menu,UUID viewer){this.menu=menu;this.viewer=viewer;}public Inventory getInventory(){return inventory;}}
}
