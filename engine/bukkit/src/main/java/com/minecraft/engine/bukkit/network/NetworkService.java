package com.minecraft.engine.bukkit.network;

import com.minecraft.common.network.NetworkProtocol;
import com.minecraft.common.network.RedisRegistry;
import com.minecraft.common.network.ServerRecord;
import com.minecraft.engine.bukkit.Engine;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.*;

public final class NetworkService {
    private final Engine engine;
    private final RedisRegistry redis;
    private final String id, kind, group, host;
    private final int port;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "flame-redis");
        thread.setDaemon(true);
        return thread;
    });
    private volatile Map<String, ServerRecord> records = Collections.emptyMap();
    private volatile long timestamp;
    private volatile int local;
    private volatile int maxPlayers;
    private volatile long lastWarning;

    public NetworkService(Engine engine) {
        this.engine = engine;
        org.bukkit.configuration.file.FileConfiguration config = engine.getConfig();
        this.id = config.getString("server-id", "lobby-main");
        this.kind = resolve(config.getString("server-type", "auto"), ServerRecord.kindOf(id), "server-type");
        this.group = resolve(config.getString("server-group", "auto"), ServerRecord.groupOf(id), "server-group");
        String configuredHost = config.getString("network.host", "");
        String serverIp = Bukkit.getIp();
        this.host = configuredHost.isEmpty() ? (serverIp == null || serverIp.isEmpty() ? "127.0.0.1" : serverIp) : configuredHost;
        int configuredPort = config.getInt("network.port", 0);
        this.port = configuredPort >= 1 && configuredPort <= 65535 ? configuredPort : Bukkit.getPort();
        String password = System.getenv("FLAME_REDIS_PASSWORD");
        this.redis = new RedisRegistry(config.getString("redis.host", "127.0.0.1"), config.getInt("redis.port", 6379),
                password == null ? config.getString("redis.password", "") : password, config.getString("redis.prefix", "flamemc"));
    }

    public String id() { return id; }
    public String kind() { return kind; }
    public String group() { return group; }

    public void enable() {
        engine.getServer().getMessenger().registerOutgoingPluginChannel(engine, NetworkProtocol.CHANNEL);
        Bukkit.getScheduler().runTaskTimer(engine, () -> {
            local = Bukkit.getOnlinePlayers().size();
            maxPlayers = Bukkit.getMaxPlayers();
        }, 0, 20);
        worker.scheduleWithFixedDelay(this::heartbeat, 0, 3, TimeUnit.SECONDS);
    }

    public void disable() {
        worker.shutdownNow();
        engine.getServer().getMessenger().unregisterOutgoingPluginChannel(engine);
        try {
            redis.unregister(id);
        } catch (Exception ignored) {
        }
        records = Collections.emptyMap();
    }

    private void heartbeat() {
        try {
            redis.register(ServerRecord.of(id, kind, group, local, maxPlayers, host, port));
            long now = System.currentTimeMillis();
            Map<String, ServerRecord> fresh = new HashMap<>();
            for (ServerRecord record : redis.all()) {
                if (!record.isStale(now)) fresh.put(record.id(), record);
            }
            records = Collections.unmodifiableMap(fresh);
            timestamp = now;
        } catch (Exception exception) {
            records = Collections.emptyMap();
            warn(exception);
        }
    }

    private void warn(Exception exception) {
        long now = System.currentTimeMillis();
        if (now - lastWarning < 60000) return;
        lastWarning = now;
        engine.getLogger().warning("Redis indisponível: " + exception.getClass().getSimpleName());
    }

    private boolean fresh() {
        return timestamp > 0 && System.currentTimeMillis() - timestamp <= 10000;
    }

    public ServerRecord server(String server) {
        return fresh() ? records.get(server) : null;
    }

    public Integer count(String server) {
        ServerRecord record = server(server);
        return record == null ? null : record.players();
    }

    public List<String> gameServers(String gameGroup) {
        List<ServerRecord> matching = matching(ServerRecord.KIND_GAME, gameGroup);
        List<String> ids = new ArrayList<>();
        for (ServerRecord record : matching) ids.add(record.id());
        return ids;
    }

    public List<ServerRecord> lobbies(String homeGroup) {
        return matching(ServerRecord.KIND_LOBBY, homeGroup);
    }

    public ServerRecord lobby(String homeGroup, int index) {
        List<ServerRecord> lobbies = lobbies(homeGroup);
        return index >= 1 && index <= lobbies.size() ? lobbies.get(index - 1) : null;
    }

    public String bestLobby(String homeGroup) {
        ServerRecord best = null;
        for (ServerRecord record : lobbies(homeGroup)) {
            if (record.isFull()) continue;
            if (best == null || record.players() < best.players()) best = record;
        }
        return best == null ? null : best.id();
    }

    public Integer total(String gameGroup) {
        if (!fresh()) return null;
        int total = 0;
        for (ServerRecord record : matching(ServerRecord.KIND_GAME, gameGroup)) total += record.players();
        return total;
    }

    public Integer totalPlayers() {
        if (!fresh()) return null;
        int total = 0;
        for (ServerRecord record : records.values()) {
            if (!record.isProxy()) total += record.players();
        }
        return total;
    }

    private List<ServerRecord> matching(String recordKind, String recordGroup) {
        List<ServerRecord> matching = new ArrayList<>();
        if (!fresh()) return matching;
        for (ServerRecord record : records.values()) {
            if (recordKind.equals(record.kind()) && recordGroup.equals(record.group())) matching.add(record);
        }
        matching.sort((left, right) -> ServerRecord.compareIds(left.id(), right.id()));
        return matching;
    }

    public void connect(Player player, String server) {
        if (count(server) == null) {
            player.sendMessage("§cServidor indisponível.");
            return;
        }
        player.sendPluginMessage(engine, NetworkProtocol.CHANNEL, NetworkProtocol.request("Connect", server));
    }

    private String resolve(String configured, String fallback, String label) {
        if (configured == null || "auto".equalsIgnoreCase(configured)) return fallback;
        String value = configured.toLowerCase(Locale.ROOT);
        if (value.matches("[a-z0-9-]{1,32}")) return value;
        engine.getLogger().warning("Valor inválido em " + label + "; usando " + fallback);
        return fallback;
    }
}
