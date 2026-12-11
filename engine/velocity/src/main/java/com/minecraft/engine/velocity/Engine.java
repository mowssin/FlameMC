package com.minecraft.engine.velocity;

import com.google.inject.Inject;
import com.minecraft.common.network.RedisRegistry;
import com.minecraft.common.network.ServerRecord;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerInfo;
import com.velocitypowered.api.proxy.server.ServerPing;
import com.velocitypowered.api.util.Favicon;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

@Plugin(id="engine", name="Engine", version="0.3.0", authors={"nyko"})
public final class Engine {
    public static final String MOTD = "§r             §6§lFLAME §7- §e§oloja.flamemc.com.br§r\n              §b§lHARDCORE GAMES §d§lNETWORK";
    private final com.velocitypowered.api.proxy.ProxyServer proxy;
    private final Logger logger;
    private final Path data;
    private final Map<String, InetSocketAddress> dynamic = new HashMap<>();
    private volatile List<ServerRecord> records = Collections.emptyList();
    private volatile long lastSync, lastWarning;
    private RedisRegistry registry;
    private Favicon icon;

    @Inject public Engine(com.velocitypowered.api.proxy.ProxyServer proxy,Logger logger,@DataDirectory Path data){this.proxy=proxy;this.logger=logger;this.data=data;}

    @Subscribe public void onInitialize(ProxyInitializeEvent event){
        try {Files.createDirectories(data);Path file=data.resolve("server-icon.png");if(!Files.exists(file)){try(InputStream in=getClass().getResourceAsStream("/server-icon.png")){if(in==null)throw new IOException("Icon missing");Files.copy(in,file);}}icon=Favicon.create(file);}
        catch(IOException | IllegalArgumentException e){logger.warn("Não foi possível carregar server-icon.png",e);}
        try {
            registry = new RedisRegistry(env("FLAME_REDIS_HOST","127.0.0.1"), Integer.parseInt(env("FLAME_REDIS_PORT","6379")),
                    env("FLAME_REDIS_PASSWORD",""), env("FLAME_REDIS_PREFIX","flamemc"));
            sync();
            proxy.getScheduler().buildTask(this, this::sync).repeat(Duration.ofSeconds(3)).schedule();
        } catch (RuntimeException exception) {
            logger.error("Configuração do Redis inválida; descoberta de servidores desativada", exception);
        }
    }

    private void sync() {
        long now = System.currentTimeMillis();
        List<ServerRecord> discovered = new ArrayList<>();
        try {
            for (ServerRecord record : registry.all()) {
                if (!record.isProxy() && !record.isStale(now)) discovered.add(record);
            }
        } catch (Exception exception) {
            warn("Redis indisponível: " + exception.getClass().getSimpleName());
            return;
        }
        discovered.sort((left, right) -> ServerRecord.compareIds(left.id(), right.id()));
        records = discovered;
        lastSync = now;
        synchronized (dynamic) {
            Set<String> seen = new HashSet<>();
            for (ServerRecord record : discovered) {
                seen.add(record.id());
                InetSocketAddress address = new InetSocketAddress(record.host(), record.port());
                InetSocketAddress current = dynamic.get(record.id());
                Optional<RegisteredServer> existing = proxy.getServer(record.id());
                if (existing.isPresent()) {
                    if (current == null) continue;
                    if (current.equals(address)) continue;
                    proxy.unregisterServer(existing.get().getServerInfo());
                    dynamic.remove(record.id());
                }
                try {
                    proxy.registerServer(new ServerInfo(record.id(), address));
                    dynamic.put(record.id(), address);
                    logger.info("Servidor registrado: {} ({}:{})", record.id(), record.host(), record.port());
                } catch (Exception exception) {
                    warn("Não foi possível registrar " + record.id() + ": " + exception.getMessage());
                }
            }
            Iterator<Map.Entry<String, InetSocketAddress>> iterator = dynamic.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, InetSocketAddress> entry = iterator.next();
                if (seen.contains(entry.getKey())) continue;
                proxy.getServer(entry.getKey()).ifPresent(server -> proxy.unregisterServer(server.getServerInfo()));
                logger.info("Servidor removido: {}", entry.getKey());
                iterator.remove();
            }
        }
    }

    @Subscribe public void onChooseInitialServer(PlayerChooseInitialServerEvent event) {
        if (event.getInitialServer().isPresent()) return;
        ServerRecord best = bestLobby("main");
        if (best == null) best = bestLobby(null);
        if (best == null) return;
        proxy.getServer(best.id()).ifPresent(event::setInitialServer);
    }

    private ServerRecord bestLobby(String group) {
        if (lastSync == 0 || System.currentTimeMillis() - lastSync > 10000) return null;
        ServerRecord best = null;
        for (ServerRecord record : records) {
            if (!record.isLobby() || record.isFull()) continue;
            if (group != null && !group.equals(record.group())) continue;
            if (best == null || record.players() < best.players()
                    || (record.players() == best.players() && ServerRecord.compareIds(record.id(), best.id()) < 0)) best = record;
        }
        return best;
    }

    private void warn(String message) {
        long now = System.currentTimeMillis();
        if (now - lastWarning < 60000) return;
        lastWarning = now;
        logger.warn(message);
    }

    private static String env(String name,String fallback){String v=System.getenv(name);return v==null?fallback:v;}

    @Subscribe public void onPing(ProxyPingEvent event){ServerPing.Builder ping=event.getPing().asBuilder().description(LegacyComponentSerializer.legacySection().deserialize(MOTD));if(icon!=null)ping.favicon(icon);event.setPing(ping.build());}
}
