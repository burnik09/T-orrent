package org.finki.torrent.common;

import java.io.File;
import java.nio.file.Files;

public class Test {
    public static void main(String[] args) throws Exception {
        File original = new File("test_original.bin");
        byte[] dummy = new byte[1024 * 1024];
        new java.util.Random().nextBytes(dummy);
        Files.write(original.toPath(), dummy);

        PieceFileManager sourceMgr = new PieceFileManager(original, Protocol_TCP.PIECE_SIZE);
        FileMetadata meta = sourceMgr.createMetadata();
        System.out.println("File ID: " + meta.fileId + ", Парчиња: " + meta.pieceCount);

        File copy = new File("test_copy.bin.part");
        PieceFileManager destMgr = new PieceFileManager(copy, Protocol_TCP.PIECE_SIZE);

        for (int i = meta.pieceCount - 1; i >= 0; i--) {
            byte[] piece = sourceMgr.readPiece(i, meta.fileSize);
            boolean valid = PieceFileManager.verifyPiece(piece, meta.pieceHashes.get(i));
            System.out.println("Парче #" + i + " валидно: " + valid);
            if (valid) {
                destMgr.writePiece(i, piece);
            }
        }

        original.delete();
        copy.delete();
    }
}