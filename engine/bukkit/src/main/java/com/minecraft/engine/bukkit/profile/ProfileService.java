package com.minecraft.engine.bukkit.profile;

import com.minecraft.api.profile.Profile;
import com.minecraft.engine.bukkit.Engine;
import org.bukkit.entity.Player;

public final class ProfileService {
    private final Engine engine;

    public ProfileService(Engine engine) { this.engine = engine; }

    public Profile get(Player player) {
        long first = player.getFirstPlayed();
        long last = player.getLastPlayed();
        long now = System.currentTimeMillis();
        long[] dates=engine.statistics().dates(player.getUniqueId());if(dates!=null){first=dates[0];last=dates[1];}
        return new Profile(player.getUniqueId(), first > 0 ? first : now,
                last > 0 ? last : now, engine.ranks().get(player));
    }

    public String rank(Player player) {
        return engine.ranks().get(player).displayName();
    }
}
