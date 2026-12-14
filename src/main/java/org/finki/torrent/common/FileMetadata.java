package org.finki.torrent.common;

import java.util.List;

public class FileMetadata {
    public String fileId;
    public String fileName;
    public long fileSize;
    public int pieceSize;
    public int pieceCount;
    public List<String> pieceHashes; // SHA-256 hex за секое парче

    public FileMetadata() {}

    public FileMetadata(String fileId, String fileName, long fileSize, int pieceSize, List<String> pieceHashes) {
        this.fileId = fileId;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.pieceSize = pieceSize;
        this.pieceCount = pieceHashes.size();
        this.pieceHashes = pieceHashes;
    }
}