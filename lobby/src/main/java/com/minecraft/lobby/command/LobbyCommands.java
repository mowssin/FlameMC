package com.minecraft.lobby.command;
import com.minecraft.api.home.Home;
import com.minecraft.api.statistic.HgMode;
import com.minecraft.lobby.Lobby;
import com.minecraft.lobby.menu.MenuService;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.*;
public final class LobbyCommands implements CommandExecutor,TabCompleter {
    private final Lobby lobby;
    public LobbyCommands(Lobby lobby){this.lobby=lobby;}
    private void msg(CommandSender s,String m){s.sendMessage(MenuService.color(m));}
    public boolean onCommand(CommandSender sender,Command command,String label,String[] args){String cmd=command.getName();
        if(cmd.equals("hgstats")){if(!admin(sender,"flame.hg.admin")){msg(sender,"&cSem permissão.");return true;}if(args.length!=7||!args[0].equalsIgnoreCase("add")){msg(sender,"&c/hgstats add <player> <mix|league> <wins> <kills> <exp> <coins>");return true;}Player target=Bukkit.getPlayerExact(args[1]);if(target==null){msg(sender,"&cJogador precisa estar online.");return true;}try{HgMode mode=HgMode.valueOf(args[2].toUpperCase(Locale.ROOT));long w=Long.parseLong(args[3]),k=Long.parseLong(args[4]),xp=Long.parseLong(args[5]),c=Long.parseLong(args[6]);if(w<0||k<0||xp<0||c<0)throw new IllegalArgumentException();String color=lobby.engine().ranks().get(target).displayName().substring(0,2);lobby.engine().statistics().record(target.getUniqueId(),target.getName(),color,mode,w,k,xp,c).whenComplete((ignored,error)->Bukkit.getScheduler().runTask(lobby,()->msg(sender,error==null?"&aEstatísticas salvas.":"&cNão foi possível salvar as estatísticas.")));}catch(IllegalArgumentException e){msg(sender,"&cModo ou valores inválidos.");}return true;}
        if(!(sender instanceof Player)){msg(sender,"&cComando disponível apenas no jogo.");return true;}Player p=(Player)sender;
        if(cmd.equals("home")){if(args.length==0){lobby.homes().enter(p,Home.MAIN);return true;}Optional<Home> home=Home.byId(args[0]);if(!home.isPresent()){msg(p,"&c/home <main|hardcore-games|duels|pvp|academy|clan-x-clan>");return true;}lobby.homes().enter(p,home.get());}
        else if(cmd.equals("sethome")){if(!admin(p,"flame.home.admin")){msg(p,"&cSem permissão.");return true;}Optional<Home> home=args.length==1?Home.byId(args[0]):Optional.empty();if(!home.isPresent()){msg(p,"&c/sethome <home>");return true;}if(home.get()==Home.MAIN){msg(p,"&cO spawn do Main é fixo em 0.5, 60.0, 0.5.");return true;}if(home.get()!=lobby.homes().local()){msg(p,"&cDefina o spawn no servidor do lobby correspondente.");return true;}lobby.homes().setSpawn(home.get(),p.getLocation());msg(p,"&aHome definida: "+home.get().id());}
        else if(cmd.equals("hgholo")){if(lobby.homes().local()!=Home.HARDCORE_GAMES){msg(p,"&cComando disponível apenas no lobby HG.");return true;}if(!admin(p,"flame.hg.admin")){msg(p,"&cSem permissão.");return true;}if(args.length!=2||!args[0].equalsIgnoreCase("set")||!lobby.holograms().valid(args[1])){msg(p,"&c/hgholo set <wins|ranking|kills|mode>");return true;}lobby.holograms().set(args[1],p.getLocation());msg(p,"&aHolograma definido: "+args[1]);}return true;}
    private boolean admin(CommandSender sender,String permission){return sender instanceof Player?com.minecraft.api.rank.RankHierarchy.canManage(lobby.engine().ranks().get((Player)sender),com.minecraft.api.rank.Rank.ADMIN):sender.hasPermission(permission);}
    public List<String> onTabComplete(CommandSender s,Command c,String alias,String[] args){List<String> choices=new ArrayList<>();String name=c.getName();if((name.equals("home")||name.equals("sethome")&&admin(s,"flame.home.admin"))&&args.length==1){for(Home h:Home.values())choices.add(h.id());}else if(name.equals("hgholo")&&admin(s,"flame.hg.admin")){if(args.length==1)choices.add("set");if(args.length==2)choices.addAll(Arrays.asList("wins","ranking","kills","mode"));}else if(name.equals("hgstats")&&admin(s,"flame.hg.admin")){if(args.length==1)choices.add("add");if(args.length==2)for(Player p:Bukkit.getOnlinePlayers())choices.add(p.getName());if(args.length==3)choices.addAll(Arrays.asList("mix","league"));}String prefix=args.length==0?"":args[args.length-1].toLowerCase(Locale.ROOT);choices.removeIf(x->!x.toLowerCase(Locale.ROOT).startsWith(prefix));return choices;}
}
