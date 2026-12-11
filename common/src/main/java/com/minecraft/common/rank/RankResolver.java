package com.minecraft.common.rank;

import com.minecraft.api.rank.Rank;
import java.util.Objects;
import java.util.function.Predicate;

/** Resolves the highest explicitly granted rank, never a visual tag. */
public final class RankResolver {
    private RankResolver() {}

    public static Rank resolve(Predicate<String> hasPermission) {
        Objects.requireNonNull(hasPermission, "hasPermission");
        for (Rank rank : Rank.ordered()) {
            if (rank != Rank.MEMBRO && hasPermission.test(rank.permission())) return rank;
        }
        return Rank.MEMBRO;
    }
}
