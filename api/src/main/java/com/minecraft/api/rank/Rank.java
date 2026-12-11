package com.minecraft.api.rank;

import java.util.*;

/** Functional account rank. Display tags are managed separately. */
public enum Rank {
    ADMIN("admin", "&4Admin", 100, RankType.STAFF),
    MODPLUS("modplus", "&5Moderador+", 99, RankType.STAFF),
    MOD("mod", "&5Moderador", 98, RankType.STAFF),
    TRIAL("trial", "&5Trial", 97, RankType.STAFF),
    HELPER("helper", "&9Helper", 96, RankType.STAFF),
    CREATORPLUS("creatorplus", "&3Creator+", 95, RankType.SPECIAL),
    CREATOR("creator", "&3Creator", 94, RankType.SPECIAL),
    STUDIO("studio", "&dStudio", 93, RankType.SPECIAL),
    BETA("beta", "&1Beta", 92, RankType.VIP),
    NATAL("natal", "&cNatal", 91, RankType.VIP),
    HALLOWEEN("halloween", "&5Halloween", 90, RankType.VIP),
    FERIAS_VERDE("ferias-verde", "&aFérias", 89, RankType.VIP),
    FLAME("flame", "&6Flame", 88, RankType.VIP),
    MEMBRO("membro", "&7Membro", 0, RankType.DEFAULT);

    private final String id;
    private final String displayName;
    private final int weight;
    private final RankType type;
    private static final List<Rank> ORDERED;
    private static final Map<String, Rank> BY_ID;

    static {
        List<Rank> ranks = new ArrayList<>(Arrays.asList(values()));
        ranks.sort(Comparator.comparingInt(Rank::weight).reversed());
        ORDERED = Collections.unmodifiableList(ranks);
        Map<String, Rank> index = new HashMap<>();
        for (Rank rank : ranks) {
            if (index.put(rank.id(), rank) != null) throw new IllegalStateException("Duplicate rank ID: " + rank.id());
        }
        BY_ID = Collections.unmodifiableMap(index);
    }

    Rank(String id, String displayName, int weight, RankType type) {
        this.id = id;
        this.displayName = displayName;
        this.weight = weight;
        this.type = type;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public int weight() { return weight; }
    public RankType type() { return type; }
    public String permission() { return "flame.rank." + id; }
    public static List<Rank> ordered() { return ORDERED; }
    public static Optional<Rank> byId(String id) {
        return Optional.ofNullable(id == null ? null : BY_ID.get(id.toLowerCase(Locale.ROOT)));
    }
}
