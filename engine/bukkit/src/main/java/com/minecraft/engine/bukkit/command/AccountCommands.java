package com.minecraft.engine.bukkit.command;

import com.minecraft.api.profile.AccountSnapshot;
import com.minecraft.api.rank.Rank;
import com.minecraft.api.rank.RankHierarchy;
import com.minecraft.api.tag.Tag;
import com.minecraft.engine.bukkit.Engine;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import java.text.SimpleDateFormat;
import java.util.*;
import org.bukkit.plugin.IllegalPluginAccessException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AccountCommands implements CommandExecutor, TabCompleter {
    private static final String NO_PERMISSION = "&cVoc\u00ea n\u00e3o possui permiss\u00e3o para usar este comando.";
    private static final Pattern DURATION = Pattern.compile("([1-9][0-9]*)([smhdw])", Pattern.CASE_INSENSITIVE);
    private final Engine engine;

    public AccountCommands(Engine engine) { this.engine = engine; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("tag")) return tags(sender, args);
        if (args.length == 0) {
            if (!(sender instanceof Player)) { message(sender, "&cUse /acc <nick> no console."); return true; }
            show(sender, (Player)sender);
            return true;
        }
        if (args.length >= 2 && isRankAction(args[1])) return manageRank(sender, args);
        if (args.length != 1) { help(sender); return true; }
        String targetName = args[0];
        boolean self = sender instanceof Player && ((Player)sender).getName().equalsIgnoreCase(targetName);
        Player target = self ? (Player)sender : findOnline(targetName);
        if (!self && !canViewOthers(sender)) { message(sender, NO_PERMISSION); return true; }
        if (target != null) show(sender, target);
        else showOffline(sender, targetName);
        return true;
    }

    private boolean tags(CommandSender sender, String[] args) {
        if (args.length != 0) { message(sender, "&cUse /tag para ver suas tags."); return true; }
        if (!(sender instanceof Player)) { message(sender, "&cEste comando só pode ser usado no jogo."); return true; }
        Player player = (Player)sender;
        engine.statistics().findAccount(player.getUniqueId()).whenComplete((account, error) -> runOnMain(() -> {
            if (error != null) { message(sender, "&cNão foi possível carregar suas tags."); return; }
            List<Tag> tags = new ArrayList<>(account == null ? Collections.singletonList(Tag.MEMBRO) : account.tags());
            Rank effectiveRank = engine.ranks().get(player);
            Tag rankTag = Tag.byId(effectiveRank.id()).orElse(Tag.MEMBRO);
            if (rankTag != Tag.MEMBRO && !tags.contains(rankTag)) tags.add(rankTag);
            tags.sort(Comparator.comparingInt(Tag::weight).reversed().thenComparing(Tag::id));
            StringJoiner names = new StringJoiner("&7, ");
            for (Tag tag : tags) names.add(tagColor(tag) + tag.displayName());
            message(sender, "&aSuas tags: " + names);
        }));
        return true;
    }

    private void show(CommandSender sender, Player target) {
        engine.statistics().findAccount(target.getUniqueId()).whenComplete((account, error) -> runOnMain(() -> {
            if (error != null) { message(sender, "&cNão foi possível carregar a conta."); return; }
            if (account == null) { message(sender, "&cConta ainda não carregada. Tente novamente em alguns segundos."); return; }
            render(sender, account, target.isOnline() ? engine.ranks().get(target) : account.assignedRank());
        }));
    }

    private void showOffline(CommandSender sender, String name) {
        engine.statistics().findAccount(name).whenComplete((account, error) -> runOnMain(() -> {
            if (error != null) { message(sender, "&cNão foi possível carregar a conta."); return; }
            if (account == null) { message(sender, "&cJogador não encontrado."); return; }
            render(sender, account, account.assignedRank());
        }));
    }

    private void render(CommandSender sender, AccountSnapshot account, Rank rank) {
        String source = "Atribuído automaticamente";
        if (account.hasAssignedRank() && account.assignedRank() == rank) {
            Long expiry = account.rankExpiresAt();
            source = expiry == null ? "Vitalício" : "expira em " + date(expiry);
        }
        String type = account.id().version() == 3 ? "Offline" : "Original";
        message(sender, "&6&lConta de " + account.name());
        message(sender, "&aUsuário: &f" + account.name() + " &7(ID: " + account.id().toString().substring(0, 8) + ")");
        message(sender, "&aTipo: &f" + type);
        message(sender, "&aRank: " + rank.displayName() + " &7- &f" + source);
        message(sender, "&aPrimeiro login: &f" + date(account.firstLogin()));
        message(sender, "&aÚltimo login: &f" + date(account.lastLogin()));
        message(sender, "&aVersão: &f1.8");
    }

    private boolean manageRank(CommandSender sender, String[] args) {
        if (!canManageRanks(sender)) { message(sender, NO_PERMISSION); return true; }
        if (args.length < 2 || args.length > 3) { rankHelp(sender); return true; }
        String action = args[1].toLowerCase(Locale.ROOT);
        boolean set = action.startsWith("rankset");
        String rankId = action.substring(set ? 7 : 10);
        Rank rank = Rank.byId(rankId).orElse(null);
        if (rank == null) { rankHelp(sender); return true; }
        Long expiry = null;
        if (set && args.length == 3) {
            try { expiry = Math.addExact(System.currentTimeMillis(), durationMillis(args[2])); }
            catch (IllegalArgumentException | ArithmeticException exception) {
                message(sender, "&cTempo inválido. Use, por exemplo, 30m, 7d ou 2w."); return true;
            }
        } else if (!set && args.length != 2) { rankHelp(sender); return true; }
        if (rank == Rank.MEMBRO && expiry != null) { message(sender, "&cO rank Membro não pode ter duração."); return true; }
        String targetName = args[0];
        Player online = findOnline(targetName);
        java.util.concurrent.CompletableFuture<AccountSnapshot> lookup = online == null
                ? engine.statistics().findAccount(targetName)
                : engine.statistics().findAccount(online.getUniqueId());
        boolean setting = set;
        Long duration = expiry;
        lookup.whenComplete((account, lookupError) -> {
            if (lookupError != null || account == null) {
                runOnMain(() -> message(sender, lookupError == null ? "&cJogador não encontrado; ele precisa entrar uma vez primeiro." : "&cNão foi possível localizar a conta."));
                return;
            }
            java.util.concurrent.CompletableFuture<?> change = setting
                    ? engine.statistics().setRank(account.id(), rank, duration)
                    : engine.statistics().removeRank(account.id(), rank);
            change.whenComplete((result, changeError) -> runOnMain(() -> {
                if (changeError != null) { message(sender, "&cNão foi possível atualizar o rank."); return; }
                if (!setting && !Boolean.TRUE.equals(result)) { message(sender, "&cEsse jogador não possui esse rank."); return; }
                String actionName = setting ? "recebeu" : "removeu";
                String timing = setting ? (duration == null ? " vitalício" : " temporariamente") : "";
                message(sender, "&a" + account.name() + " " + actionName + " o rank " + rank.displayName() + timing + "&a.");
            }));
        });
        return true;
    }

    private boolean canViewOthers(CommandSender sender) {
        if (sender instanceof ConsoleCommandSender) return true;
        if (!(sender instanceof Player)) return sender.hasPermission("flame.account.view.others");
        Player player = (Player)sender;
        return player.hasPermission("flame.account.view.others") || engine.ranks().get(player) == Rank.ADMIN;
    }

    private boolean canManageRanks(CommandSender sender) {
        return sender instanceof ConsoleCommandSender
                || (sender instanceof Player && RankHierarchy.canManage(engine.ranks().get((Player)sender), Rank.ADMIN));
    }

    private static boolean isRankAction(String value) {
        String action = value.toLowerCase(Locale.ROOT);
        return action.startsWith("rankset") || action.startsWith("rankremove");
    }

    private static Player findOnline(String name) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(name)) return player;
        }
        return null;
    }

    private static long durationMillis(String value) {
        Matcher matcher = DURATION.matcher(value);
        if (!matcher.matches()) throw new IllegalArgumentException("duration");
        long amount = Long.parseLong(matcher.group(1));
        long multiplier;
        switch (matcher.group(2).toLowerCase(Locale.ROOT)) {
            case "s": multiplier = 1000L; break;
            case "m": multiplier = 60_000L; break;
            case "h": multiplier = 3_600_000L; break;
            case "d": multiplier = 86_400_000L; break;
            case "w": multiplier = 604_800_000L; break;
            default: throw new IllegalArgumentException("unit");
        }
        return Math.multiplyExact(amount, multiplier);
    }

    private String date(long timestamp) {
        if (timestamp <= 0) return "Nunca";
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.ROOT);
        String zone = engine.getConfig().getString("statistics.timezone", "America/Sao_Paulo");
        format.setTimeZone(TimeZone.getTimeZone(zone));
        return format.format(new Date(timestamp));
    }

    private static String tagColor(Tag tag) {
        return tag.prefix().length() >= 2 ? tag.prefix().substring(0, 2) : "&7";
    }

    private static void message(CommandSender sender, String text) {
        sender.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', text));
    }

    private void runOnMain(Runnable task) {
        try { Bukkit.getScheduler().runTask(engine, task); }
        catch (IllegalPluginAccessException ignored) { }
    }

    private static void help(CommandSender sender) {
        message(sender, "&c/acc [nick]");
        rankHelp(sender);
    }

    private static void rankHelp(CommandSender sender) {
        message(sender, "&c/acc <nick> rankset<rank> [tempo] &7(30m, 7d, 2w; sem tempo = vitalício)");
        message(sender, "&c/acc <nick> rankremove<rank>");
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender instanceof Player && command.getName().equalsIgnoreCase("acc")) {
            return Collections.emptyList();
        }
        if (args.length == 2 && command.getName().equalsIgnoreCase("acc") && canManageRanks(sender)) {
            List<String> values = new ArrayList<>();
            for (Rank rank : Rank.ordered()) {
                values.add("rankset" + rank.id());
                values.add("rankremove" + rank.id());
            }
            String prefix = args[1].toLowerCase(Locale.ROOT);
            values.removeIf(value -> !value.toLowerCase(Locale.ROOT).startsWith(prefix));
            return values;
        }
        return Collections.emptyList();
    }
}
