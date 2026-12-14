package org.finki.torrent.common;

import java.util.List;

public class TrackerRequest {
    public String type;
    public String peerId;
    public int peerPort;
    public FileMetadata metadata;
    public String fileId;
    public int completedPieces;
    public boolean isSeeder;
    public List<String> activeFiles;

    public TrackerRequest() {}
}