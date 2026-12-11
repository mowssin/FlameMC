package com.minecraft.api.profile;

import com.minecraft.api.rank.Rank;
import com.minecraft.api.tag.Tag;
import java.util.*;

/** Read-only account data shared by Bukkit services and commands. */
public final class AccountSnapshot {
    private final UUID id;
    private final String name;
    private final long firstLogin;
    private final long lastLogin;
    private final Rank assignedRank;
    private final Long rankExpiresAt;
    private final List<Tag> tags;

    public AccountSnapshot(UUID id, String name, long firstLogin, long lastLogin,
                           Rank assignedRank, Long rankExpiresAt, List<Tag> tags) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.firstLogin = firstLogin;
        this.lastLogin = lastLogin;
        this.assignedRank = Objects.requireNonNull(assignedRank, "assignedRank");
        this.rankExpiresAt = rankExpiresAt;
        this.tags = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(tags, "tags")));
    }

    public UUID id() { return id; }
    public String name() { return name; }
    public long firstLogin() { return firstLogin; }
    public long lastLogin() { return lastLogin; }
    public Rank assignedRank() { return assignedRank; }
    public boolean hasAssignedRank() { return assignedRank != Rank.MEMBRO; }
    public Long rankExpiresAt() { return rankExpiresAt; }
    public List<Tag> tags() { return tags; }
}
