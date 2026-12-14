package org.finki.torrent.common;

public class PeerInfo {
    public String peerId;
    public String ip;
    public int port;
    public boolean isSeeder;
    public int completedPieces;
    public transient long lastSeen; // transient за Gson да не го серијализира непотребно

    public PeerInfo() {}

    public PeerInfo(String peerId, String ip, int port, boolean isSeeder, int completedPieces) {
        this.peerId = peerId;
        this.ip = ip;
        this.port = port;
        this.isSeeder = isSeeder;
        this.completedPieces = completedPieces;
        this.lastSeen = System.currentTimeMillis();
    }
}