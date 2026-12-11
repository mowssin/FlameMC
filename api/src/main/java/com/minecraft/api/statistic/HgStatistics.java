package com.minecraft.api.statistic;
import java.util.*;
/** Immutable lifetime and calendar-month statistics for a single HG mode. */
public final class HgStatistics {
    public final UUID player; public final String name, color, month;
    public final HgMode mode; public final long wins,kills,experience,monthlyWins,monthlyKills,coins;
    public HgStatistics(UUID player,String name,String color,HgMode mode,String month,long wins,long kills,long experience,long monthlyWins,long monthlyKills,long coins){
        this.player=Objects.requireNonNull(player);this.name=Objects.requireNonNull(name);this.color=Objects.requireNonNull(color);this.mode=Objects.requireNonNull(mode);this.month=Objects.requireNonNull(month);
        if(wins<0||kills<0||experience<0||monthlyWins<0||monthlyKills<0||coins<0)throw new IllegalArgumentException("negative statistics");
        this.wins=wins;this.kills=kills;this.experience=experience;this.monthlyWins=monthlyWins;this.monthlyKills=monthlyKills;this.coins=coins;
    }
    public static HgStatistics empty(UUID id,String name,HgMode mode,String month){return new HgStatistics(id,name,"&7",mode,month,0,0,0,0,0,0);}
    public HgStatistics inMonth(String current){return month.equals(current)?this:new HgStatistics(player,name,color,mode,current,wins,kills,experience,0,0,coins);}
    public HgStatistics add(String name,String color,String current,long w,long k,long xp,long c){
        if(w<0||k<0||xp<0)throw new IllegalArgumentException("negative result");HgStatistics base=inMonth(current);
        return new HgStatistics(player,name,color,mode,current,Math.addExact(wins,w),Math.addExact(kills,k),Math.addExact(experience,xp),Math.addExact(base.monthlyWins,w),Math.addExact(base.monthlyKills,k),Math.addExact(coins,c));
    }
}
