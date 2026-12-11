package com.minecraft.common.network;
import java.io.*;
public final class NetworkProtocol {
    public static final String CHANNEL = "BungeeCord";
    private NetworkProtocol() {}
    public static byte[] request(String operation,String target) {
        try { ByteArrayOutputStream buffer=new ByteArrayOutputStream(); DataOutputStream out=new DataOutputStream(buffer); out.writeUTF(operation);out.writeUTF(target);out.flush();return buffer.toByteArray(); }
        catch(IOException ex){throw new IllegalArgumentException(ex);}
    }
    public static Count readCount(byte[] data) throws IOException {
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));
        if(!"PlayerCount".equals(in.readUTF())) return null;
        String server=in.readUTF(); int count=in.readInt();
        if(count<0 || in.available()!=0) throw new IOException("Invalid count");
        return new Count(server,count);
    }
    public static final class Count {
        public final String server; public final int players;
        Count(String server,int players){this.server=server;this.players=players;}
    }
}
