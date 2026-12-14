package org.finki.torrent.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class Protocol_TCP {
    public static final int TRACKER_PORT = 5000;
    public static final int PIECE_SIZE = 256 * 1024; // 256 KB

    public static final byte MSG_HANDSHAKE = 0x01;
    public static final byte MSG_BITFIELD = 0x02;
    public static final byte MSG_REQUEST_PIECE = 0x03;
    public static final byte MSG_PIECE_DATA = 0x04;
    public static final byte MSG_HAVE = 0x05;
    public static final byte MSG_BUSY = 0x06;

    public static void sendJson(DataOutputStream out, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();
    }

    public static String readJson(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length <= 0 || length > 10_000_000) {
            throw new IOException("Invalid JSON length: " + length);
        }
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}