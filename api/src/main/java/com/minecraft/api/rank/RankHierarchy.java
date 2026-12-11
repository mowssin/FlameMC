package com.minecraft.api.rank;

import java.util.Objects;

/** Central rank-weight rules for staff actions against another rank. */
public final class RankHierarchy {
    private RankHierarchy() { }

    /** Equal rank may perform same-tier actions; lower ranks cannot manage higher ranks. */
    public static boolean canManage(Rank actor, Rank target) {
        return Objects.requireNonNull(actor, "actor").weight()
                >= Objects.requireNonNull(target, "target").weight();
    }

    public static boolean isAtLeast(Rank rank, RankType type) {
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(type, "type");
        switch (type) {
            case DEFAULT: return true;
            case VIP: return rank.type() == RankType.VIP || rank.type() == RankType.SPECIAL || rank.type() == RankType.STAFF;
            case SPECIAL: return rank.type() == RankType.SPECIAL || rank.type() == RankType.STAFF;
            case STAFF: return rank.type() == RankType.STAFF;
            default: return false;
        }
    }
}
