package org.finki.torrent.tracker;

import com.google.gson.Gson;
import org.finki.torrent.common.*;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.net.Socket;
import java.nio.file.Files;
import java.util.Random;

public class TestTrackerClient {
    private static final Gson gson = new Gson();

    private static TrackerResponse sendToTracker(TrackerRequest req) throws Exception {
        try (Socket socket = new Socket("127.0.0.1", Protocol_TCP.TRACKER_PORT);
             DataOutputStream out = new DataOutputStream(socket.getOutputStream());
             DataInputStream in = new DataInputStream(socket.getInputStream())) {

            Protocol_TCP.sendJson(out, gson.toJson(req));
            String replyJson = Protocol_TCP.readJson(in);
            return gson.fromJson(replyJson, TrackerResponse.class);
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. Креирај привремен тест фајл од 1 MB и извади метаподатоци
        File tempFile = new File("tracker_test_dummy.bin");
        byte[] dummy = new byte[1024 * 1024];
        new Random().nextBytes(dummy);
        Files.write(tempFile.toPath(), dummy);

        PieceFileManager manager = new PieceFileManager(tempFile, Protocol_TCP.PIECE_SIZE);
        FileMetadata meta = manager.createMetadata();
        tempFile.delete(); // веднаш го бришеме, ни требаа само метаподатоците

        // 2. Peer 1 (Seeder) ја регистрира датотеката на Tracker-от
        TrackerRequest registerReq = new TrackerRequest();
        registerReq.type = "REGISTER_FILE";
        registerReq.peerId = "peer-1";
        registerReq.peerPort = 6001;
        registerReq.metadata = meta;

        TrackerResponse regRes = sendToTracker(registerReq);
        System.out.println("1. REGISTER_FILE одговор: " + regRes.status + " -> " + regRes.message);

        // 3. Peer 2 (Leecher) бара листа на достапни датотеки
        TrackerRequest listReq = new TrackerRequest();
        listReq.type = "LIST_FILES";
        TrackerResponse listRes = sendToTracker(listReq);
        System.out.println("2. LIST_FILES број на фајлови: " + listRes.availableFiles.size());

        // 4. Peer 2 (Leecher) бара peers за тој fileId
        TrackerRequest getPeersReq = new TrackerRequest();
        getPeersReq.type = "GET_PEERS";
        getPeersReq.fileId = meta.fileId;
        getPeersReq.peerId = "peer-2";
        getPeersReq.peerPort = 6002;

        TrackerResponse peersRes = sendToTracker(getPeersReq);
        System.out.println("3. GET_PEERS одговор: " + peersRes.status + " | Најдени peers: " + peersRes.peers.size());
        for (PeerInfo p : peersRes.peers) {
            System.out.printf("   -> Peer: %s | IP: %s:%d | Seeder: %b%n", p.peerId, p.ip, p.port, p.isSeeder);
        }
    }
}
