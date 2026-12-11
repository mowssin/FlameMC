package com.minecraft.common.database;
import com.minecraft.api.statistic.*;
import java.sql.*;
import java.util.*;
import java.time.*;
public final class SqlStatistics {
    private final Database db;private final ZoneId zone;
    public SqlStatistics(Database db,ZoneId zone){this.db=db;this.zone=zone;}
    public String month(){return YearMonth.now(zone).toString();}
    public void login(UUID id,String name,String color,long now)throws SQLException{validatePlayer(id,name);validateColor(color);if(now<0)throw new IllegalArgumentException("invalid login timestamp");try(Connection c=db.open()){
        if(db.isSqlite()){
            try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO players (uuid,name,first_login,last_login,rank_color) VALUES (?,?,?,?,?)")){p.setString(1,id.toString());p.setString(2,name);p.setLong(3,now);p.setLong(4,now);p.setString(5,color);p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("UPDATE players SET name=?,last_login=?,rank_color=? WHERE uuid=?")){p.setString(1,name);p.setLong(2,now);p.setString(3,color);p.setString(4,id.toString());p.executeUpdate();}
            return;
        }
        String sql=db.upsert("players",new String[]{"uuid"},new String[]{"name","last_login","rank_color"},false,"first_login");
        try(PreparedStatement p=c.prepareStatement(sql)){p.setString(1,id.toString());p.setString(2,name);p.setLong(3,now);p.setString(4,color);p.setLong(5,now);p.executeUpdate();}}}
    public long[] dates(UUID id)throws SQLException{try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT first_login,last_login FROM players WHERE uuid=?")){p.setString(1,id.toString());try(ResultSet rs=p.executeQuery()){return rs.next()?new long[]{rs.getLong(1),rs.getLong(2)}:null;}}}
    public void record(UUID id,String name,String game,String mode,long wins,long losses,long kills,long deaths,long experience,long coins)throws SQLException{
        validatePlayer(id,name);long[] delta={wins,losses,kills,deaths,experience,coins};for(long n:delta)if(n<0)throw new IllegalArgumentException("negative delta");if(game==null||mode==null||!game.matches("[a-z0-9-]{1,32}")||!mode.matches("[a-z0-9-]{1,40}"))throw new IllegalArgumentException("game/mode");
        try(Connection c=db.open()){c.setAutoCommit(false);try{
            if(db.isSqlite()){
                long now=System.currentTimeMillis();
                try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO players (uuid,name,first_login,last_login) VALUES (?,?,?,?)")){p.setString(1,id.toString());p.setString(2,name);p.setLong(3,now);p.setLong(4,now);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("UPDATE players SET name=? WHERE uuid=?")){p.setString(1,name);p.setString(2,id.toString());p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO game_statistics (player_id,game,mode) VALUES (?,?,?)")){p.setString(1,id.toString());p.setString(2,game);p.setString(3,mode);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("UPDATE game_statistics SET wins=wins+?,losses=losses+?,kills=kills+?,deaths=deaths+?,experience=experience+?,coins=coins+? WHERE player_id=? AND game=? AND mode=?")){for(int i=0;i<delta.length;i++)p.setLong(i+1,delta[i]);p.setString(7,id.toString());p.setString(8,game);p.setString(9,mode);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO monthly_statistics (player_id,game,mode,period) VALUES (?,?,?,?)")){p.setString(1,id.toString());p.setString(2,game);p.setString(3,mode);p.setString(4,month());p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("UPDATE monthly_statistics SET wins=wins+?,kills=kills+? WHERE player_id=? AND game=? AND mode=? AND period=?")){p.setLong(1,wins);p.setLong(2,kills);p.setString(3,id.toString());p.setString(4,game);p.setString(5,mode);p.setString(6,month());p.executeUpdate();}
            }else{
                String playerSql=db.upsert("players",new String[]{"uuid"},new String[]{"name"},false,"first_login","last_login");
                try(PreparedStatement p=c.prepareStatement(playerSql)){p.setString(1,id.toString());p.setString(2,name);long now=System.currentTimeMillis();p.setLong(3,now);p.setLong(4,now);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement(db.upsert("game_statistics",new String[]{"player_id","game","mode"},new String[]{"wins","losses","kills","deaths","experience","coins"},true))){p.setString(1,id.toString());p.setString(2,game);p.setString(3,mode);for(int i=0;i<delta.length;i++)p.setLong(i+4,delta[i]);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement(db.upsert("monthly_statistics",new String[]{"player_id","game","mode","period"},new String[]{"wins","kills"},true))){p.setString(1,id.toString());p.setString(2,game);p.setString(3,mode);p.setString(4,month());p.setLong(5,wins);p.setLong(6,kills);p.executeUpdate();}
            }c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }
    public Map<String,Map<String,String>> player(UUID id)throws SQLException{Map<String,Map<String,String>> result=new HashMap<>();try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM game_statistics WHERE player_id=?")){p.setString(1,id.toString());try(ResultSet s=p.executeQuery()){while(s.next()){Map<String,String> row=new HashMap<>();for(String col:new String[]{"wins","losses","kills","deaths","experience","coins","streak","best_streak"})row.put(col,Long.toString(s.getLong(col)));row.put("rank",s.getString("rank_label"));result.put(s.getString("game")+"/"+s.getString("mode"),row);}}}return result;}
    private static final String HG="SELECT g.*,p.name,p.rank_color,COALESCE(m.wins,0) AS monthly_wins,COALESCE(m.kills,0) AS monthly_kills FROM game_statistics g LEFT JOIN players p ON p.uuid=g.player_id LEFT JOIN monthly_statistics m ON m.player_id=g.player_id AND m.game=g.game AND m.mode=g.mode AND m.period=? WHERE g.game='hg' AND g.mode=?";
    public List<HgStatistics> hg(UUID id,HgMode mode,LeaderboardType type)throws SQLException{if(mode==null||type==null)throw new IllegalArgumentException("mode/type required");String period=month();String field=type==LeaderboardType.WINS?"monthly_wins":type==LeaderboardType.KILLS?"monthly_kills":"g.experience";String sql=HG+(id!=null?" AND g.player_id=?":" ORDER BY "+field+" DESC, p.name ASC, g.player_id ASC LIMIT "+type.limit());List<HgStatistics> out=new ArrayList<>();try(Connection c=db.open();PreparedStatement p=c.prepareStatement(sql)){p.setString(1,period);p.setString(2,mode.name().toLowerCase(Locale.ROOT));if(id!=null)p.setString(3,id.toString());try(ResultSet s=p.executeQuery()){while(s.next()){String name=s.getString("name");if(name==null)name=s.getString("player_id").substring(0,8);out.add(new HgStatistics(UUID.fromString(s.getString("player_id")),name,s.getString("rank_color")==null?"&7":s.getString("rank_color"),mode,period,s.getLong("wins"),s.getLong("kills"),s.getLong("experience"),s.getLong("monthly_wins"),s.getLong("monthly_kills"),s.getLong("coins")));}}}return out;}
    private static void validatePlayer(UUID id,String name){if(id==null||name==null||!name.matches("[A-Za-z0-9_]{1,16}"))throw new IllegalArgumentException("invalid player identity");}
    private static void validateColor(String color){if(color==null||!color.matches("&[0-9a-f]"))throw new IllegalArgumentException("invalid rank color");}
}
