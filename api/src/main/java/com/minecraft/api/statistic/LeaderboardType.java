package com.minecraft.api.statistic;
import java.util.*;
import java.util.stream.*;
public enum LeaderboardType {
    WINS(100), RANKING(200), KILLS(100);
    private final int limit; LeaderboardType(int limit){this.limit=limit;}
    public int limit(){return limit;} public int pages(){return limit/10;}
    public long value(HgStatistics s){switch(this){case WINS:return s.monthlyWins;case KILLS:return s.monthlyKills;default:return s.experience;}}
    public List<HgStatistics> sorted(Collection<HgStatistics> rows,HgMode mode,String month){
        return rows.stream().filter(s->s.mode==mode).map(s->s.inMonth(month)).filter(s->value(s)>0)
            .sorted(Comparator.comparingLong(this::value).reversed().thenComparing(s->s.name,String.CASE_INSENSITIVE_ORDER).thenComparing(s->s.player))
            .limit(limit).collect(Collectors.toList());
    }
}
