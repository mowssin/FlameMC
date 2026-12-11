package com.minecraft.api.tag;

import java.util.*;

/** Decorative tags; rank association never grants permissions. */
public enum Tag {
    ADMIN("admin", "Admin", "&4&lADMIN &4", 100, true),
    MODPLUS("modplus", "Moderador+", "&5&lMOD+ &5", 99, true),
    MOD("mod", "Moderador", "&5&lMOD &5", 98, true),
    TRIAL("trial", "Trial", "&5&lTRIAL &5", 97, true),
    HELPER("helper", "Helper", "&9&lHELPER &9", 96, true),
    CREATORPLUS("creatorplus", "Creator+", "&3&lCREATOR+ &3", 95),
    CREATOR("creator", "Creator", "&b&lCREATOR &b", 94),
    STUDIO("studio", "Studio", "&d&lSTUDIO &d", 93),
    BETA("beta", "Beta", "&1&lBETA &1", 92),
    NATAL("natal", "Natal", "&c&lNATAL &c", 91),
    HALLOWEEN("halloween", "Halloween", "&5&lHALLOWEEN &5", 90),
    FERIAS_VERDE("ferias-verde", "Férias", "&a&lFÉRIAS &a", 89),
    FLAME("flame", "Flame", "&6&lFLAME &6", 88),
    SPARK("spark", "Spark", "&e&lSPARK &e", 87),
    MEMBRO("membro", "Membro", "&7", 0);

    private final String id;
    private final String displayName;
    private final String prefix;
    private final int weight;
    private final boolean staffOnly;
    private static final List<Tag> ORDERED;
    private static final Map<String, Tag> BY_ID;

    static {
        List<Tag> tags = new ArrayList<>(Arrays.asList(values()));
        tags.sort(Comparator.comparingInt(Tag::weight).reversed());
        ORDERED = Collections.unmodifiableList(tags);
        Map<String, Tag> index = new HashMap<>();
        for (Tag tag : tags) {
            if (index.put(tag.id(), tag) != null) throw new IllegalStateException("Duplicate tag ID: " + tag.id());
        }
        BY_ID = Collections.unmodifiableMap(index);
    }

    Tag(String id, String displayName, String prefix, int weight) {
        this(id, displayName, prefix, weight, false);
    }

    Tag(String id, String displayName, String prefix, int weight, boolean staffOnly) {
        this.id = id;
        this.displayName = displayName;
        this.prefix = prefix;
        this.weight = weight;
        this.staffOnly = staffOnly;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String prefix() { return prefix; }
    public int weight() { return weight; }
    public boolean staffOnly() { return staffOnly; }
    public String format(String playerName) { return prefix + Objects.requireNonNull(playerName, "playerName"); }
    public static List<Tag> ordered() { return ORDERED; }
    public static Optional<Tag> byId(String id) {
        return Optional.ofNullable(id == null ? null : BY_ID.get(id.toLowerCase(Locale.ROOT)));
    }
}
