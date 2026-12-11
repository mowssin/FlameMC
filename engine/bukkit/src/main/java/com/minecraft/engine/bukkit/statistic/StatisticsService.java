package com.minecraft.engine.bukkit.statistic;
import com.minecraft.api.statistic.*;
import com.minecraft.api.profile.AccountSnapshot;
import com.minecraft.api.rank.Rank;
import com.minecraft.common.database.*;
import com.minecraft.engine.bukkit.Engine;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;
public final class StatisticsService implements AutoCloseable {
    private final Engine engine;private final Database database;private final SqlStatistics store;private final AccountStore accounts;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"flame-sql");t.setDaemon(true);return t;});
    private final Map<UUID,String> active=new ConcurrentHashMap<>();private final Map<UUID,Map<String,Map<String,String>>> cache=new ConcurrentHashMap<>();private final Map<UUID,long[]> dates=new ConcurrentHashMap<>();private final Map<UUID,List<HgStatistics>> hg=new ConcurrentHashMap<>();private final Map<UUID,AccountSnapshot> accountCache=new ConcurrentHashMap<>();private volatile Map<String,List<HgStatistics>> leaders=Collections.emptyMap();private volatile boolean ready;private boolean initialized;
    public StatisticsService(Engine engine){this.engine=engine;org.bukkit.configuration.file.FileConfiguration c=engine.getConfig();Database.Type type=Database.Type.valueOf(c.getString("database.type","sqlite").toUpperCase(Locale.ROOT));String url=c.getString("database.url","");if(url.isEmpty()&&type==Database.Type.SQLITE)url="jdbc:sqlite:"+engine.getDataFolder().toPath().resolve("flame.db").toAbsolutePath();database=new Database(type,url,c.getString("database.user",""),secret("FLAME_DB_PASSWORD",c.getString("database.password","")));store=new SqlStatistics(database,ZoneId.of(c.getString("statistics.timezone","America/Sao_Paulo")));accounts=new AccountStore(database);worker.scheduleWithFixedDelay(this::refresh,0,5,TimeUnit.SECONDS);}
    private static String secret(String name,String fallback){String s=System.getenv(name);return s==null?fallback:s;}
    private void init()throws Exception{if(!initialized){database.migrate();initialized=true;}}
    private void refresh(){try{init();for(UUID id:active.keySet())load(id);Map<String,List<HgStatistics>> next=new HashMap<>();for(HgMode m:HgMode.values())for(LeaderboardType t:LeaderboardType.values())next.put(m.name()+t.name(),t.sorted(store.hg(null,m,t),m,month()));leaders=next;ready=true;}catch(Exception e){ready=false;engine.getLogger().log(Level.WARNING,"SQL refresh failed",e);}}
    private void load(UUID id)throws Exception{Map<String,Map<String,String>> row=store.player(id);List<HgStatistics> h=new ArrayList<>();for(HgMode m:HgMode.values())h.addAll(store.hg(id,m,LeaderboardType.RANKING));long[] d=store.dates(id);AccountSnapshot account=accounts.find(id);if(active.containsKey(id)){cache.put(id,row);hg.put(id,h);if(d!=null)dates.put(id,d);if(account!=null)accountCache.put(id,account);}}
    public void join(UUID id,String name,String color){active.put(id,name);worker.execute(()->{try{init();store.login(id,name,color,System.currentTimeMillis());accounts.ensureMemberTag(id);load(id);}catch(Exception e){engine.getLogger().log(Level.WARNING,"SQL login failed",e);}});}
    public void quit(UUID id){active.remove(id);cache.remove(id);hg.remove(id);dates.remove(id);accountCache.remove(id);}
    public long[] dates(UUID id){long[] d=dates.get(id);return d==null?null:d.clone();}
    public boolean ready(){return ready;}public String month(){return store.month();}
    public AccountSnapshot account(UUID id){return accountCache.get(id);}
    public Rank assignedRank(UUID id){AccountSnapshot account=accountCache.get(id);if(account==null||!account.hasAssignedRank())return null;Long expiry=account.rankExpiresAt();return expiry==null||expiry>System.currentTimeMillis()?account.assignedRank():null;}
    public CompletableFuture<AccountSnapshot> findAccount(UUID id){return CompletableFuture.supplyAsync(()->{try{init();return accounts.find(id);}catch(Exception e){throw new CompletionException(e);}},worker);}
    public CompletableFuture<AccountSnapshot> findAccount(String name){return CompletableFuture.supplyAsync(()->{try{init();return accounts.findByName(name);}catch(Exception e){throw new CompletionException(e);}},worker);}
    public CompletableFuture<AccountSnapshot> setRank(UUID id,Rank rank,Long expiresAt){return CompletableFuture.supplyAsync(()->{try{init();accounts.setRank(id,rank,expiresAt);AccountSnapshot account=accounts.find(id);if(account!=null&&active.containsKey(id))accountCache.put(id,account);return account;}catch(Exception e){throw new CompletionException(e);}},worker);}
    public CompletableFuture<Boolean> removeRank(UUID id,Rank rank){return CompletableFuture.supplyAsync(()->{try{init();boolean removed=accounts.removeRank(id,rank);AccountSnapshot account=accounts.find(id);if(account!=null&&active.containsKey(id))accountCache.put(id,account);return removed;}catch(Exception e){throw new CompletionException(e);}},worker);}
    public HgStatistics get(UUID id,String name,HgMode mode){for(HgStatistics s:hg.getOrDefault(id,Collections.emptyList()))if(s.mode==mode)return s.inMonth(month());return HgStatistics.empty(id,name,mode,month());}
    public List<HgStatistics> leaderboard(LeaderboardType type,HgMode mode){return type.sorted(leaders.getOrDefault(mode.name()+type.name(),Collections.emptyList()),mode,month());}
    public CompletableFuture<Void> record(UUID id,String name,String color,HgMode mode,long wins,long kills,long xp,long coins){return recordGame(id,name,"hg",mode.name().toLowerCase(Locale.ROOT),wins,0,kills,0,xp,coins);}
    public CompletableFuture<Void> recordGame(UUID id,String name,String game,String mode,long wins,long losses,long kills,long deaths,long xp,long coins){return CompletableFuture.runAsync(()->{try{init();store.record(id,name,game,mode,wins,losses,kills,deaths,xp,coins);accounts.ensureMemberTag(id);if(active.containsKey(id))load(id); }catch(Exception e){throw new CompletionException(e);}},worker);}
    public String value(UUID id,String key,String field){Map<String,Map<String,String>> rows=cache.get(id);if(rows==null||!ready)return "...";Map<String,String> row=rows.get(key);if("rank".equals(field))return row==null?"Bronze I":row.getOrDefault(field,"Bronze I");
        if(key.equals("hg/all"))return sum(rows,Arrays.asList("hg/mix","hg/league"),field);
        if(key.equals("academy/arenas"))return sum(rows,Arrays.asList("academy/anchor","academy/ninja"),field);
        if(field.equals("kdr")||field.equals("winrate"))return ratio(n(row,field.equals("kdr")?"kills":"wins"),n(row,field.equals("kdr")?"deaths":"losses"),field);
        return Long.toString(n(row,field));}
    private String sum(Map<String,Map<String,String>> rows,List<String> keys,String field){long a=0,b=0;for(String k:keys){Map<String,String> row=rows.get(k);a+=n(row,field.equals("kdr")?"kills":field);b+=n(row,"deaths");}return field.equals("kdr")?ratio(a,b,field):Long.toString(a);}
    private long n(Map<String,String> row,String field){return row==null?0:Long.parseLong(row.getOrDefault(field,"0"));}
    private String ratio(long a,long b,String field){if(a==0)return "0";double v=field.equals("kdr")?(double)a/Math.max(1,b):100.0*a/((double)a+b);return java.math.BigDecimal.valueOf(v).setScale(2,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
    public void close(){worker.shutdown();try{if(!worker.awaitTermination(5,TimeUnit.SECONDS))worker.shutdownNow();}catch(InterruptedException e){worker.shutdownNow();Thread.currentThread().interrupt();}}
}
