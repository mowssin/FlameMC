package com.minecraft.common.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Minimal RESP2 client for the dynamic server registry. Use only a private Redis endpoint. */
public final class RedisRegistry {
    private static final int MAX_KEYS = 9998;
    private final String host, password, prefix;
    private final int port;

    public RedisRegistry(String host, int port, String password, String prefix) {
        if (host == null || host.trim().isEmpty() || host.length() > 255) throw new IllegalArgumentException("Redis host");
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Redis port");
        if (prefix == null || !prefix.matches("[A-Za-z0-9_-]{1,40}")) throw new IllegalArgumentException("Redis prefix");
        this.host = host;
        this.port = port;
        this.password = password;
        this.prefix = prefix;
    }

    private String key(String id) {
        if (!ServerRecord.isValidId(id)) throw new IllegalArgumentException("Server id");
        return prefix + ":server:" + id;
    }

    public void register(ServerRecord record) throws IOException {
        try (Session session = new Session()) {
            session.call("SET", key(record.id()), record.encode(), "EX", Integer.toString(ServerRecord.TTL_SECONDS));
        }
    }

    public void unregister(String id) throws IOException {
        try (Session session = new Session()) {
            session.call("DEL", key(id));
        }
    }

    public ServerRecord find(String id) throws IOException {
        try (Session session = new Session()) {
            Object value = session.call("GET", key(id));
            if (value == null) return null;
            try {
                return ServerRecord.decode(id, value.toString());
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
    }

    public List<ServerRecord> all() throws IOException {
        try (Session session = new Session()) {
            List<String> keys = new ArrayList<>();
            String cursor = "0";
            do {
                Object reply = session.call("SCAN", cursor, "MATCH", prefix + ":server:*", "COUNT", "200");
                if (!(reply instanceof List)) throw new IOException("Unexpected SCAN reply");
                List<?> parts = (List<?>) reply;
                if (parts.size() != 2 || !(parts.get(1) instanceof List)) throw new IOException("Unexpected SCAN reply");
                cursor = String.valueOf(parts.get(0));
                for (Object key : (List<?>) parts.get(1)) {
                    if (key == null) continue;
                    if (keys.size() >= MAX_KEYS) throw new IOException("Too many servers in Redis");
                    keys.add(key.toString());
                }
            } while (!"0".equals(cursor));

            if (keys.isEmpty()) return Collections.emptyList();
            String[] command = new String[keys.size() + 1];
            command[0] = "MGET";
            for (int index = 0; index < keys.size(); index++) command[index + 1] = keys.get(index);
            Object response = session.call(command);
            if (!(response instanceof List)) throw new IOException("Unexpected Redis reply");

            List<ServerRecord> records = new ArrayList<>();
            String keyPrefix = prefix + ":server:";
            Iterator<?> values = ((List<?>) response).iterator();
            for (String key : keys) {
                Object value = values.next();
                if (value == null || !key.startsWith(keyPrefix)) continue;
                String id = key.substring(keyPrefix.length());
                if (!ServerRecord.isValidId(id)) continue;
                try {
                    records.add(ServerRecord.decode(id, value.toString()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return records;
        }
    }

    private final class Session implements Closeable {
        final Socket socket = new Socket();
        final InputStream in;
        final OutputStream out;

        Session() throws IOException {
            try {
                socket.connect(new InetSocketAddress(host, port), 1500);
                socket.setSoTimeout(1500);
                in = new BufferedInputStream(socket.getInputStream());
                out = new BufferedOutputStream(socket.getOutputStream());
                if (password != null && !password.isEmpty()) call("AUTH", password);
            } catch (IOException | RuntimeException ex) {
                socket.close();
                throw ex;
            }
        }

        Object call(String... args) throws IOException {
            write("*" + args.length + "\r\n");
            for (String arg : args) {
                byte[] bytes = arg.getBytes(StandardCharsets.UTF_8);
                write("$" + bytes.length + "\r\n");
                out.write(bytes);
                write("\r\n");
            }
            out.flush();
            return read();
        }

        void write(String value) throws IOException {
            out.write(value.getBytes(StandardCharsets.UTF_8));
        }

        String line() throws IOException {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            int value;
            while ((value = in.read()) != -1) {
                if (value == 13) {
                    if (in.read() != 10) throw new IOException("Bad RESP");
                    return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
                }
                if (buffer.size() > 65536) throw new IOException("RESP line too large");
                buffer.write(value);
            }
            throw new EOFException();
        }

        Object read() throws IOException {
            int type = in.read();
            if (type == -1) throw new EOFException();
            String value = line();
            switch (type) {
                case '+':
                    return value;
                case '-':
                    throw new IOException("Redis rejected command: " + value);
                case ':':
                    return value;
                case '$': {
                    int length = Integer.parseInt(value);
                    if (length == -1) return null;
                    if (length < 0 || length > 65536) throw new IOException("RESP size");
                    byte[] bytes = new byte[length];
                    new DataInputStream(in).readFully(bytes);
                    if (in.read() != 13 || in.read() != 10) throw new IOException("Bad RESP");
                    return new String(bytes, StandardCharsets.UTF_8);
                }
                case '*': {
                    int size = Integer.parseInt(value);
                    if (size < 0 || size > 10000) throw new IOException("RESP array");
                    List<Object> items = new ArrayList<>();
                    for (int index = 0; index < size; index++) items.add(read());
                    return items;
                }
                default:
                    throw new IOException("Bad RESP type");
            }
        }

        public void close() throws IOException {
            socket.close();
        }
    }
}
