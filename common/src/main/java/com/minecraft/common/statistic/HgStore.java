package com.minecraft.common.statistic;
import com.minecraft.api.statistic.*;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
/** Locked, atomic file store. Share a local filesystem path across backends on the same host. */
public final class HgStore {
    private final Path file, lock; private final ZoneId zone;
    public HgStore(Path path,ZoneId zone){file=path.toAbsolutePath().normalize();lock=file.resolveSibling(file.getFileName()+".lock");this.zone=zone;}
    public String month(){return YearMonth.now(zone).toString();}
    private static String key(UUID id,HgMode mode){return id+"."+mode.name();}
    public synchronized List<HgStatistics> load() throws IOException{return locked(()->new ArrayList<>(read().values()));}
    public synchronized List<HgStatistics> record(UUID id,String name,String color,HgMode mode,long wins,long kills,long xp,long coins) throws IOException{
        if(!name.matches("[A-Za-z0-9_]{1,16}")||!color.matches("&[0-9a-f]"))throw new IllegalArgumentException("invalid player metadata");
        return locked(()->{Map<String,HgStatistics> rows=read();String k=key(id,mode), month=month();
            HgStatistics previous=rows.getOrDefault(k,HgStatistics.empty(id,name,mode,month));
            rows.put(k,previous.add(name,color,month,wins,kills,xp,coins));write(rows);return new ArrayList<>(rows.values());});
    }
    private Map<String,HgStatistics> read() throws IOException{
        Map<String,HgStatistics> rows=new HashMap<>();if(!Files.exists(file))return rows;Properties p=new Properties();try(InputStream in=Files.newInputStream(file)){p.load(in);}
        try{for(String k:p.stringPropertyNames()){String[] id=k.split("\\.");String[] v=p.getProperty(k).split("\\|",-1);if(id.length!=2||v.length!=9)throw new IllegalArgumentException(k);
            HgStatistics s=new HgStatistics(UUID.fromString(id[0]),v[0],v[1],HgMode.valueOf(id[1]),v[2],Long.parseLong(v[3]),Long.parseLong(v[4]),Long.parseLong(v[5]),Long.parseLong(v[6]),Long.parseLong(v[7]),Long.parseLong(v[8]));rows.put(k,s);}}
        catch(RuntimeException e){throw new IOException("Invalid HG statistics file; refusing to overwrite it",e);}return rows;
    }
    private void write(Map<String,HgStatistics> rows) throws IOException{
        Properties p=new Properties();for(Map.Entry<String,HgStatistics> e:rows.entrySet()){HgStatistics s=e.getValue();p.setProperty(e.getKey(),String.join("|",s.name,s.color,s.month,""+s.wins,""+s.kills,""+s.experience,""+s.monthlyWins,""+s.monthlyKills,""+s.coins));}
        Path tmp=Files.createTempFile(file.getParent(),"hg-",".tmp");try{try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"FlameMC HG statistics");}try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
    private <T>T locked(IO<T> work)throws IOException{Files.createDirectories(file.getParent());try(FileChannel c=FileChannel.open(lock,StandardOpenOption.CREATE,StandardOpenOption.WRITE);FileLock ignored=c.lock()){return work.run();}}
    private interface IO<T>{T run()throws IOException;}
}
