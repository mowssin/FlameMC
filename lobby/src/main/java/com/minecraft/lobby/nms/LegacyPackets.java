package com.minecraft.lobby.nms;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import java.lang.reflect.*;
/** Explicit legacy NMS boundary; Bukkit remains the public API elsewhere. */
public final class LegacyPackets {
    private final String pkg;private final Class<?> packet,component,world,living,stand;
    private final Constructor<?> text,header,armor,spawn,destroy;private final Field head,foot;
    public LegacyPackets()throws ReflectiveOperationException{
        String rev=org.bukkit.Bukkit.getServer().getClass().getPackage().getName();rev=rev.substring(rev.lastIndexOf('.')+1);pkg="net.minecraft.server."+rev+".";
        packet=type("Packet");component=type("IChatBaseComponent");world=type("World");living=type("EntityLiving");stand=type("EntityArmorStand");
        text=type("ChatComponentText").getConstructor(String.class);Class<?> tab=type("PacketPlayOutPlayerListHeaderFooter");header=tab.getConstructor();head=tab.getDeclaredField("a");foot=tab.getDeclaredField("b");head.setAccessible(true);foot.setAccessible(true);
        armor=stand.getConstructor(world,double.class,double.class,double.class);spawn=type("PacketPlayOutSpawnEntityLiving").getConstructor(living);destroy=type("PacketPlayOutEntityDestroy").getConstructor(int[].class);
    }
    private Class<?> type(String s)throws ClassNotFoundException{return Class.forName(pkg+s);}
    private void send(Player p,Object value)throws ReflectiveOperationException{Object handle=p.getClass().getMethod("getHandle").invoke(p);Object connection=handle.getClass().getField("playerConnection").get(handle);connection.getClass().getMethod("sendPacket",packet).invoke(connection,value);}
    public void tab(Player p,String h,String f)throws ReflectiveOperationException{Object value=header.newInstance();head.set(value,text.newInstance(h));foot.set(value,text.newInstance(f));send(p,value);}
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void title(Player p,String titleText,String subtitleText)throws ReflectiveOperationException{
        Class<?> titlePacket=type("PacketPlayOutTitle");
        Class<? extends Enum> actionType=(Class<? extends Enum>)Class.forName(titlePacket.getName()+"$EnumTitleAction");
        Object titleAction=Enum.valueOf(actionType,"TITLE"),subtitleAction=Enum.valueOf(actionType,"SUBTITLE"),timesAction=Enum.valueOf(actionType,"TIMES");
        Constructor<?> withComponent=null,withTimes=null,timingOnly=null;
        for(Constructor<?> constructor:titlePacket.getDeclaredConstructors()){
            Class<?>[] types=constructor.getParameterTypes();
            if(types.length==2&&types[0]==actionType&&component.isAssignableFrom(types[1]))withComponent=constructor;
            if(types.length==5&&types[0]==actionType&&component.isAssignableFrom(types[1])&&types[2]==int.class&&types[3]==int.class&&types[4]==int.class)withTimes=constructor;
            if(types.length==3&&types[0]==int.class&&types[1]==int.class&&types[2]==int.class)timingOnly=constructor;
        }
        if(withComponent==null||(withTimes==null&&timingOnly==null))throw new NoSuchMethodException("Unsupported legacy title packet constructors");
        withComponent.setAccessible(true);
        if(withTimes!=null){withTimes.setAccessible(true);send(p,withTimes.newInstance(timesAction,null,10,60,20));}
        else{timingOnly.setAccessible(true);send(p,timingOnly.newInstance(10,60,20));}
        send(p,withComponent.newInstance(titleAction,text.newInstance(titleText)));
        send(p,withComponent.newInstance(subtitleAction,text.newInstance(subtitleText)));
    }
    public int line(Player p,Location loc,String name)throws ReflectiveOperationException{Object w=loc.getWorld().getClass().getMethod("getHandle").invoke(loc.getWorld());Object a=armor.newInstance(w,loc.getX(),loc.getY(),loc.getZ());
        org.bukkit.entity.ArmorStand wrapper=(org.bukkit.entity.ArmorStand)stand.getMethod("getBukkitEntity").invoke(a);
        wrapper.setVisible(false);wrapper.setCustomName(name);wrapper.setCustomNameVisible(true);wrapper.setGravity(false);wrapper.setSmall(true);wrapper.setMarker(true);
        send(p,spawn.newInstance(a));return ((Number)stand.getMethod("getId").invoke(a)).intValue();}
    public void destroy(Player p,int[] ids)throws ReflectiveOperationException{if(ids.length>0)send(p,destroy.newInstance((Object)ids));}
}
