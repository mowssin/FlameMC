package com.minecraft.common.network;

import java.util.Locale;

/** Immutable server registration stored in Redis with a short TTL. */
public final class ServerRecord {
    public static final int TTL_SECONDS = 15;
    public static final String KIND_LOBBY = "lobby";
    public static final String KIND_GAME = "game";
    public static final String KIND_PROXY = "proxy";
    public static final String KIND_SERVER = "server";
    private static final String[] GAME_GROUPS = {"hg", "duels", "pvp", "academy", "clan"};

    private final String id, kind, group, host;
    private final int port, players, capacity;
    private final long heartbeat;

    public ServerRecord(String id, String kind, String group, String host, int port, int players, int capacity, long heartbeat) {
        this.id = validId(id);
        this.kind = validToken(kind, "kind");
        this.group = validToken(group, "group");
        this.host = validHost(host);
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid port");
        if (players < 0 || capacity < 0 || capacity > 1000000) throw new IllegalArgumentException("Invalid player counts");
        long now = System.currentTimeMillis();
        if (heartbeat <= 0 || heartbeat > now + 60000L) throw new IllegalArgumentException("Invalid heartbeat");
        this.port = port;
        this.players = players;
        this.capacity = capacity;
        this.heartbeat = heartbeat;
    }

    public static ServerRecord of(String id, int players, int capacity, String host, int port) {
        return new ServerRecord(id, kindOf(id), groupOf(id), host, port, players, capacity, System.currentTimeMillis());
    }

    public static ServerRecord of(String id, String kind, String group, int players, int capacity, String host, int port) {
        return new ServerRecord(id, kind, group, host, port, players, capacity, System.currentTimeMillis());
    }

    public String id() { return id; }
    public String kind() { return kind; }
    public String group() { return group; }
    public String host() { return host; }
    public int port() { return port; }
    public int players() { return players; }
    public int capacity() { return capacity; }
    public long heartbeat() { return heartbeat; }

    public boolean isLobby() { return KIND_LOBBY.equals(kind); }
    public boolean isGame() { return KIND_GAME.equals(kind); }
    public boolean isProxy() { return KIND_PROXY.equals(kind); }
    public boolean isFull() { return capacity > 0 && players >= capacity; }
    public boolean isStale(long now) { return heartbeat < now - TTL_SECONDS * 1000L; }

    String encode() {
        return kind + "|" + group + "|" + host + "|" + port + "|" + players + "|" + capacity + "|" + heartbeat;
    }

    static ServerRecord decode(String id, String raw) {
        if (raw == null) throw new IllegalArgumentException("Missing record");
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 7) throw new IllegalArgumentException("Invalid record");
        try {
            return new ServerRecord(id, parts[0], parts[1], parts[2], Integer.parseInt(parts[3]),
                    Integer.parseInt(parts[4]), Integer.parseInt(parts[5]), Long.parseLong(parts[6]));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid record", ex);
        }
    }

    public static boolean isValidId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,64}");
    }

    public static String kindOf(String id) {
        String value = validId(id).toLowerCase(Locale.ROOT);
        if (value.startsWith("lobby-")) return KIND_LOBBY;
        for (String game : GAME_GROUPS) {
            if (value.equals(game) || value.startsWith(game + "-")) return KIND_GAME;
        }
        if (value.equals("proxy")) return KIND_PROXY;
        return KIND_SERVER;
    }

    public static String groupOf(String id) {
        String value = validId(id).toLowerCase(Locale.ROOT);
        if (value.startsWith("lobby-")) return lobbyGroup(value.substring(6));
        for (String game : GAME_GROUPS) {
            if (value.equals(game) || value.startsWith(game + "-")) return game;
        }
        return value;
    }

    private static String lobbyGroup(String token) {
        if (token.startsWith("hardcore-games") || token.equals("hg") || token.startsWith("hg-")) return "hardcore-games";
        if (token.startsWith("clan-x-clan") || token.equals("cxc") || token.startsWith("cxc-")
                || token.equals("clan") || token.startsWith("clan-")) return "clan-x-clan";
        int dash = token.indexOf('-');
        return dash < 0 ? token : token.substring(0, dash);
    }

    public static int compareIds(String left, String right) {
        int i = 0, j = 0;
        while (i < left.length() && j < right.length()) {
            char a = left.charAt(i), b = right.charAt(j);
            if (Character.isDigit(a) && Character.isDigit(b)) {
                int startA = i, startB = j;
                while (i < left.length() && Character.isDigit(left.charAt(i))) i++;
                while (j < right.length() && Character.isDigit(right.charAt(j))) j++;
                String numberA = stripZeros(left.substring(startA, i));
                String numberB = stripZeros(right.substring(startB, j));
                int compared = numberA.length() != numberB.length()
                        ? Integer.compare(numberA.length(), numberB.length()) : numberA.compareTo(numberB);
                if (compared != 0) return compared;
            } else {
                char lowerA = Character.toLowerCase(a), lowerB = Character.toLowerCase(b);
                if (lowerA != lowerB) return Character.compare(lowerA, lowerB);
                i++;
                j++;
            }
        }
        return Integer.compare(left.length(), right.length());
    }

    private static String stripZeros(String number) {
        int index = 0;
        while (index < number.length() - 1 && number.charAt(index) == '0') index++;
        return number.substring(index);
    }

    private static String validId(String id) {
        if (!isValidId(id)) throw new IllegalArgumentException("Invalid server id");
        return id;
    }

    private static String validToken(String token, String label) {
        if (token == null || !token.toLowerCase(Locale.ROOT).matches("[a-z0-9-]{1,32}"))
            throw new IllegalArgumentException("Invalid " + label);
        return token.toLowerCase(Locale.ROOT);
    }

    private static String validHost(String host) {
        if (host == null || !host.matches("[A-Za-z0-9.:\\-\\[\\]_]{1,255}"))
            throw new IllegalArgumentException("Invalid host");
        return host;
    }
}
