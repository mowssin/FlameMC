package com.minecraft.common.database;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/** One SQL dialect selected per deployment; connections are opened on worker threads. */
public final class Database {
    public enum Type { SQLITE, POSTGRESQL, MYSQL, MARIADB }
    private final Type type; private final String url,user,password;
    public Database(Type type,String url,String user,String password){this.type=Objects.requireNonNull(type);this.url=Objects.requireNonNull(url);this.user=user;this.password=password;
        String prefix=type==Type.POSTGRESQL?"jdbc:postgresql:":"jdbc:"+type.name().toLowerCase(Locale.ROOT)+":";
        if(!url.startsWith(prefix))throw new IllegalArgumentException("JDBC URL does not match database type");}
    public boolean isSqlite() { return type == Type.SQLITE; }
    public boolean isMySqlCompatible() { return type == Type.MYSQL || type == Type.MARIADB; }
    public Connection open() throws SQLException {
        try {Class.forName(type==Type.SQLITE?"org.sqlite.JDBC":type==Type.POSTGRESQL?"org.postgresql.Driver":type==Type.MYSQL?"com.mysql.cj.jdbc.Driver":"org.mariadb.jdbc.Driver");}
        catch(ClassNotFoundException e){throw new SQLException("JDBC driver missing",e);}
        Connection c=type==Type.SQLITE?DriverManager.getConnection(url):DriverManager.getConnection(url,user,password);
        if(type==Type.SQLITE){try(Statement s=c.createStatement()){s.execute("PRAGMA busy_timeout=5000");s.execute("PRAGMA foreign_keys=ON");}catch(SQLException e){c.close();throw e;}}return c;
    }
    public void migrate() throws SQLException,IOException {
        try(Connection c=open(); Statement s=c.createStatement(); InputStream in=Database.class.getResourceAsStream("/database/V001.sql")){
            if(in==null)throw new IOException("Missing database/V001.sql");if(type==Type.SQLITE)s.execute("PRAGMA journal_mode=WAL");
            ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] bytes=new byte[4096];int n;while((n=in.read(bytes))!=-1)buf.write(bytes,0,n);
            for(String statement:new String(buf.toByteArray(),StandardCharsets.UTF_8).split(";"))if(!statement.trim().isEmpty())s.execute(statement.trim());
            String ranksSql=type==Type.SQLITE?"INSERT OR REPLACE INTO ranks (id,display_name,weight,rank_type) VALUES (?,?,?,?)":upsert("ranks",new String[]{"id"},new String[]{"display_name","weight","rank_type"},false);
            try(PreparedStatement p=c.prepareStatement(ranksSql)){for(com.minecraft.api.rank.Rank rank:com.minecraft.api.rank.Rank.ordered()){p.setString(1,rank.id());p.setString(2,rank.displayName());p.setInt(3,rank.weight());p.setString(4,rank.type().name().toLowerCase(Locale.ROOT));p.executeUpdate();}}
            String tagsSql=type==Type.SQLITE?"INSERT OR REPLACE INTO tags (id,prefix,weight) VALUES (?,?,?)":upsert("tags",new String[]{"id"},new String[]{"prefix","weight"},false);
            try(PreparedStatement p=c.prepareStatement(tagsSql)){for(com.minecraft.api.tag.Tag tag:com.minecraft.api.tag.Tag.ordered()){p.setString(1,tag.id());p.setString(2,tag.prefix());p.setInt(3,tag.weight());p.executeUpdate();}}
            String rankTagsSql=type==Type.SQLITE
                    ? "INSERT OR IGNORE INTO rank_tags (rank_id,tag_id) VALUES (?,?)"
                    : isMySqlCompatible()
                        ? "INSERT IGNORE INTO rank_tags (rank_id,tag_id) VALUES (?,?)"
                        : "INSERT INTO rank_tags (rank_id,tag_id) VALUES (?,?) ON CONFLICT (rank_id,tag_id) DO NOTHING";
            try(PreparedStatement p=c.prepareStatement(rankTagsSql)){
                for(com.minecraft.api.rank.Rank rank:com.minecraft.api.rank.Rank.ordered()){
                    p.setString(1,rank.id());p.setString(2,rank.id());p.executeUpdate();
                }
            }
            try(Statement s=c.createStatement()){s.executeUpdate("INSERT INTO player_tags (player_id,tag_id) SELECT p.uuid,'membro' FROM players p WHERE NOT EXISTS (SELECT 1 FROM player_tags t WHERE t.player_id=p.uuid AND t.tag_id='membro')");}
            String migrationSql=type==Type.SQLITE?"INSERT OR REPLACE INTO schema_migrations (version,applied_at) VALUES (?,?)":upsert("schema_migrations",new String[]{"version"},new String[]{"applied_at"},false);
            try(PreparedStatement p=c.prepareStatement(migrationSql)){p.setInt(1,1);p.setLong(2,System.currentTimeMillis());p.executeUpdate();}
        }
    }
    /** SQL for atomic inserts/increments. Identifiers are internal constants, not user inputs. */
    public String upsert(String table,String[] keys,String[] values,boolean add){
        return upsert(table,keys,values,add,new String[0]);
    }

    /** Adds insert-only columns without changing their values on conflict. */
    public String upsert(String table,String[] keys,String[] values,boolean add,String... insertOnly){
        requireIdentifier(table);
        requireIdentifiers(keys,"keys");
        requireIdentifiers(values,"values");
        requireIdentifiers(insertOnly,"insert-only columns");
        if(keys.length==0||values.length==0)throw new IllegalArgumentException("Upsert requires key and value columns");
        Set<String> unique=new HashSet<>(Arrays.asList(keys));
        for(String value:values)if(!unique.add(value))throw new IllegalArgumentException("Duplicate upsert column: "+value);
        for(String value:insertOnly)if(!unique.add(value))throw new IllegalArgumentException("Duplicate upsert column: "+value);
        List<String> all=new ArrayList<>(Arrays.asList(keys));all.addAll(Arrays.asList(values));all.addAll(Arrays.asList(insertOnly));
        String sql="INSERT INTO "+table+" ("+String.join(",",all)+") VALUES ("+String.join(",",Collections.nCopies(all.size(),"?"))+")";
        List<String> updates=new ArrayList<>();boolean mysql=type==Type.MYSQL||type==Type.MARIADB;
        for(String v:values){String incoming=mysql?"VALUES("+v+")":"excluded."+v;updates.add(v+"="+(add?table+"."+v+"+":"")+incoming);}
        return sql+(mysql?" ON DUPLICATE KEY UPDATE ":" ON CONFLICT ("+String.join(",",keys)+") DO UPDATE SET ")+String.join(",",updates);
    }

    private static void requireIdentifiers(String[] identifiers,String label){
        if(identifiers==null)throw new IllegalArgumentException("Missing "+label);
        for(String identifier:identifiers)requireIdentifier(identifier);
    }

    private static void requireIdentifier(String identifier){
        if(identifier==null||!identifier.matches("[A-Za-z_][A-Za-z0-9_]{0,62}"))
            throw new IllegalArgumentException("Invalid SQL identifier");
    }
}
