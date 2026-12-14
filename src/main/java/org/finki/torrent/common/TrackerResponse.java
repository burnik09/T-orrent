package org.finki.torrent.common;

import java.util.List;

public class TrackerResponse {
    public String status; // "OK" или "ERROR"
    public String message;
    public FileMetadata metadata;
    public List<PeerInfo> peers;
    public List<FileMetadata> availableFiles;

    public TrackerResponse() {}

    public static TrackerResponse ok(String message) {
        TrackerResponse res = new TrackerResponse();
        res.status = "OK";
        res.message = message;
        return res;
    }

    public static TrackerResponse error(String message) {
        TrackerResponse res = new TrackerResponse();
        res.status = "ERROR";
        res.message = message;
        return res;
    }
}