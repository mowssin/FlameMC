package com.minecraft.api.statistic;
public enum HgMode { MIX, LEAGUE;
    public HgMode next(){return this==MIX?LEAGUE:MIX;}
}
