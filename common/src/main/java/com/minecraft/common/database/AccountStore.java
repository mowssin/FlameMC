package com.minecraft.common.database;

import com.minecraft.api.profile.AccountSnapshot;
import com.minecraft.api.rank.Rank;
import com.minecraft.api.tag.Tag;
import java.sql.*;
import java.util.*;

/** SQL persistence for decorative tags and functional account ranks. */
public final class AccountStore {
    private final Database database;

    public AccountStore(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    public AccountSnapshot find(UUID id) throws SQLException {
        if (id == null) return null;
        UUID playerId;
        String name;
        long first;
        long last;
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT uuid,name,first_login,last_login FROM players WHERE uuid=?")) {
            statement.setString(1, id.toString());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                playerId = UUID.fromString(result.getString("uuid"));
                name = result.getString("name");
                first = result.getLong("first_login");
                last = result.getLong("last_login");
            }
            RankRecord rank = findRank(connection, playerId);
            Rank assignedRank = rank == null ? Rank.MEMBRO : rank.rank;
            List<Tag> tags = findTags(connection, playerId, assignedRank);
            return new AccountSnapshot(playerId, name, first, last,
                    assignedRank,
                    rank == null ? null : rank.expiresAt, tags);
        }
    }

    public AccountSnapshot findByName(String name) throws SQLException {
        if (name == null || !name.matches("[A-Za-z0-9_]{1,16}")) return null;
        UUID id;
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT uuid FROM players WHERE LOWER(name)=LOWER(?) ORDER BY last_login DESC LIMIT 1")) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                id = UUID.fromString(result.getString(1));
            }
        }
        return find(id);
    }

    public void ensureMemberTag(UUID id) throws SQLException {
        String sql = database.isSqlite()
                ? "INSERT OR IGNORE INTO player_tags (player_id,tag_id) VALUES (?,?)"
                : database.isMySqlCompatible()
                    ? "INSERT IGNORE INTO player_tags (player_id,tag_id) VALUES (?,?)"
                    : "INSERT INTO player_tags (player_id,tag_id) VALUES (?,?) ON CONFLICT (player_id,tag_id) DO NOTHING";
        try (Connection connection = database.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            statement.setString(2, Tag.MEMBRO.id());
            statement.executeUpdate();
        }
    }

    public void setRank(UUID id, Rank rank, Long expiresAt) throws SQLException {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rank, "rank");
        if (rank == Rank.MEMBRO) {
            if (expiresAt != null) throw new IllegalArgumentException("Membro cannot have an expiration");
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM player_ranks WHERE player_id=?")) {
                statement.setString(1, id.toString());
                statement.executeUpdate();
            }
            return;
        }
        String sql = database.upsert("player_ranks", new String[]{"player_id", "rank_id"},
                new String[]{"expires_at"}, false);
        try (Connection connection = database.open(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            statement.setString(2, rank.id());
            if (expiresAt == null) statement.setNull(3, Types.BIGINT);
            else statement.setLong(3, expiresAt);
            statement.executeUpdate();
        }
    }

    public boolean removeRank(UUID id, Rank rank) throws SQLException {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rank, "rank");
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM player_ranks WHERE player_id=? AND rank_id=?")) {
            statement.setString(1, id.toString());
            statement.setString(2, rank.id());
            return statement.executeUpdate() > 0;
        }
    }

    private RankRecord findRank(Connection connection, UUID id) throws SQLException {
        String sql = "SELECT p.rank_id,p.expires_at FROM player_ranks p " +
                "JOIN ranks r ON r.id=p.rank_id WHERE p.player_id=? " +
                "AND (p.expires_at IS NULL OR p.expires_at>?) ORDER BY r.weight DESC LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            statement.setLong(2, System.currentTimeMillis());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Optional<Rank> rank = Rank.byId(result.getString("rank_id"));
                    if (!rank.isPresent()) continue;
                    long expiry = result.getLong("expires_at");
                    return new RankRecord(rank.get(), result.wasNull() ? null : expiry);
                }
            }
        }
        return null;
    }

    private List<Tag> findTags(Connection connection, UUID id, Rank assignedRank) throws SQLException {
        Map<String, Tag> byId = new HashMap<>();
        String playerTagsSql = "SELECT p.tag_id FROM player_tags p WHERE p.player_id=?";
        try (PreparedStatement statement = connection.prepareStatement(playerTagsSql)) {
            statement.setString(1, id.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) Tag.byId(result.getString(1)).ifPresent(tag -> {
                    if (!tag.staffOnly() || assignedRank.type() == com.minecraft.api.rank.RankType.STAFF)
                        byId.put(tag.id(), tag);
                });
            }
        }
        String rankTagsSql = "SELECT rt.tag_id FROM player_ranks pr " +
                "JOIN rank_tags rt ON rt.rank_id=pr.rank_id " +
                "WHERE pr.player_id=? AND (pr.expires_at IS NULL OR pr.expires_at>?)";
        try (PreparedStatement statement = connection.prepareStatement(rankTagsSql)) {
            statement.setString(1, id.toString());
            statement.setLong(2, System.currentTimeMillis());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) Tag.byId(result.getString(1)).ifPresent(tag -> {
                    if (!tag.staffOnly() || assignedRank.type() == com.minecraft.api.rank.RankType.STAFF)
                        byId.put(tag.id(), tag);
                });
            }
        }
        List<Tag> tags = new ArrayList<>(byId.values());
        tags.sort(Comparator.comparingInt(Tag::weight).reversed().thenComparing(Tag::id));
        if (tags.isEmpty()) tags.add(Tag.MEMBRO);
        return tags;
    }

    private static final class RankRecord {
        private final Rank rank;
        private final Long expiresAt;
        private RankRecord(Rank rank, Long expiresAt) { this.rank = rank; this.expiresAt = expiresAt; }
    }
}
