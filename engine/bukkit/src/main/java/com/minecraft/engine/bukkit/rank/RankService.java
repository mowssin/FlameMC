package com.minecraft.engine.bukkit.rank;

import com.minecraft.api.rank.Rank;
import com.minecraft.engine.bukkit.statistic.StatisticsService;
import com.minecraft.common.rank.RankResolver;
import org.bukkit.entity.Player;
import java.util.Objects;

/** Bukkit adapter. Persistent assignments can be provided by a permission plugin. */
public final class RankService {
    private final StatisticsService statistics;

    public RankService(StatisticsService statistics) {
        this.statistics = Objects.requireNonNull(statistics, "statistics");
    }

    public Rank get(Player player) {
        Rank permissionRank = RankResolver.resolve(player::hasPermission);
        Rank assignedRank = statistics.assignedRank(player.getUniqueId());
        return assignedRank != null && assignedRank.weight() > permissionRank.weight()
                ? assignedRank : permissionRank;
    }
}
