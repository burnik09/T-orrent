package org.finki.torrent.common;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PieceFileManager {
    private final File file;
    private final int pieceSize;

    public PieceFileManager(File file, int pieceSize) {
        this.file = file;
        this.pieceSize = pieceSize;
    }

    public FileMetadata createMetadata() throws IOException {
        long fileSize = file.length();
        List<String> hashes = new ArrayList<>();
        byte[] buffer = new byte[pieceSize];

        try (FileInputStream fis = new FileInputStream(file)) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                byte[] actualData = (bytesRead == pieceSize) ? buffer : copyOf(buffer, bytesRead);
                hashes.add(sha256Hex(actualData));
            }
        }
        String fileId = UUID.randomUUID().toString().substring(0, 8);
        return new FileMetadata(fileId, file.getName(), fileSize, pieceSize, hashes);
    }

    public synchronized byte[] readPiece(int pieceIndex, long totalFileSize) throws IOException {
        long offset = (long) pieceIndex * pieceSize;
        int length = (int) Math.min(pieceSize, totalFileSize - offset);
        byte[] data = new byte[length];

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(offset);
            raf.readFully(data);
        }
        return data;
    }

    public synchronized void writePiece(int pieceIndex, byte[] data) throws IOException {
        long offset = (long) pieceIndex * pieceSize;
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            raf.seek(offset);
            raf.write(data);
        }
    }

    public static boolean verifyPiece(byte[] data, String expectedHash) {
        return sha256Hex(data).equalsIgnoreCase(expectedHash);
    }

    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] copyOf(byte[] src, int len) {
        byte[] dest = new byte[len];
        System.arraycopy(src, 0, dest, 0, len);
        return dest;
    }
}