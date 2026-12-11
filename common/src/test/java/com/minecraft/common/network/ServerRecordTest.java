package com.minecraft.common.network;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ServerRecordTest {
    @Test
    public void derivesLobbyIdentity() {
        assertEquals("lobby", ServerRecord.kindOf("lobby-main"));
        assertEquals("main", ServerRecord.groupOf("lobby-main"));
        assertEquals("main", ServerRecord.groupOf("lobby-main-2"));
        assertEquals("hardcore-games", ServerRecord.groupOf("lobby-hg"));
        assertEquals("clan-x-clan", ServerRecord.groupOf("lobby-cxc"));
    }

    @Test
    public void derivesGameIdentity() {
        assertEquals("game", ServerRecord.kindOf("hg-1"));
        assertEquals("hg", ServerRecord.groupOf("hg-1"));
        assertEquals("game", ServerRecord.kindOf("clan-2"));
        assertEquals("clan", ServerRecord.groupOf("clan-2"));
        assertEquals("server", ServerRecord.kindOf("evento-1"));
    }

    @Test
    public void roundTripsRecord() {
        ServerRecord record = new ServerRecord("hg-2", "game", "hg", "10.0.0.12", 25570, 17, 60, 123456789L);
        ServerRecord decoded = ServerRecord.decode(record.id(), record.encode());
        assertEquals(record.id(), decoded.id());
        assertEquals(record.kind(), decoded.kind());
        assertEquals(record.group(), decoded.group());
        assertEquals(record.host(), decoded.host());
        assertEquals(record.port(), decoded.port());
        assertEquals(record.players(), decoded.players());
        assertEquals(record.capacity(), decoded.capacity());
        assertEquals(record.heartbeat(), decoded.heartbeat());
        assertTrue(decoded.isGame());
        assertFalse(decoded.isFull());
    }

    @Test
    public void ordersIdsNaturally() {
        assertTrue(ServerRecord.compareIds("lobby-main-2", "lobby-main-10") < 0);
        assertTrue(ServerRecord.compareIds("hg-1", "hg-2") < 0);
        assertTrue(ServerRecord.compareIds("lobby-main", "lobby-main-2") < 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMalformedPayload() {
        ServerRecord.decode("hg-1", "12");
    }
}
