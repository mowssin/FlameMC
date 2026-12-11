package com.minecraft.api.profile;

import com.minecraft.api.rank.Rank;
import java.util.Objects;
import java.util.UUID;

public final class Profile {
    private final UUID id;
    private final long firstLogin, lastLogin;
    private final Rank rank;

    public Profile(UUID id, long firstLogin, long lastLogin) {
        this(id, firstLogin, lastLogin, Rank.MEMBRO);
    }

    public Profile(UUID id, long firstLogin, long lastLogin, Rank rank) {
        this.id = Objects.requireNonNull(id, "id");
        this.firstLogin = firstLogin;
        this.lastLogin = lastLogin;
        this.rank = Objects.requireNonNull(rank, "rank");
    }

    public UUID id() { return id; }
    public long firstLogin() { return firstLogin; }
    public long lastLogin() { return lastLogin; }
    public Rank rank() { return rank; }
}
