package com.minecraft.common.database;
import com.minecraft.api.statistic.*;
import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.file.*;
import java.time.ZoneId;
import java.sql.*;
import java.util.*;
public class SqlStatisticsTest {
    @Test public void roundTrip() throws Exception {
        Path dir=Files.createTempDirectory("flame-sql-test"); Path file=dir.resolve("flame.db");
        try {
            Database db=new Database(Database.Type.SQLITE,"jdbc:sqlite:"+file,"","");db.migrate();db.migrate();
            SqlStatistics stats=new SqlStatistics(db,ZoneId.of("UTC"));UUID id=UUID.randomUUID();
            stats.login(id,"Player","&6",1000);stats.login(id,"Player","&6",2000);assertArrayEquals(new long[]{1000,2000},stats.dates(id));
            stats.record(id,"Player","hg","mix",1,0,5,0,10,2);stats.record(id,"Player","hg","mix",1,0,3,1,20,3);
            stats.record(id,"Player","hg","league",0,1,1,1,5,0);
            HgStatistics result=stats.hg(id,HgMode.MIX,LeaderboardType.WINS).get(0);assertEquals(2,result.wins);assertEquals(8,result.kills);assertEquals(2,result.monthlyWins);assertEquals("&6",result.color);
            assertEquals("1",stats.player(id).get("hg/mix").get("deaths"));assertEquals(1,stats.hg(null,HgMode.MIX,LeaderboardType.RANKING).size());
            try(Connection c=db.open();Statement s=c.createStatement();ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM ranks")){assertTrue(rs.next());assertEquals(14,rs.getInt(1));}
        } finally {try(java.util.stream.Stream<Path> paths=Files.list(dir)){for(Path p:(Iterable<Path>)paths::iterator)Files.deleteIfExists(p);}Files.deleteIfExists(dir);}
    }
}
