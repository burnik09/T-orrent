package org.finki.torrent.tracker;

import com.google.gson.Gson;
import org.finki.torrent.common.*;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public class TrackerServer {
    private final int port;
    private final Gson gson = new Gson();

    // 1. Metadata Store: fileId -> FileMetadata
    private final ConcurrentHashMap<String, FileMetadata> metadataStore = new ConcurrentHashMap<>();

    // 2. Peer Registry: fileId -> (peerId -> PeerInfo)
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, PeerInfo>> swarmRegistry = new ConcurrentHashMap<>();

    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private final ScheduledExecutorService heartbeatCleaner = Executors.newSingleThreadScheduledExecutor();

    public TrackerServer(int port) {
        this.port = port;
    }

    public void start() {
        // Автоматско чистење на мртви peers на секои 15s (ако нема heartbeat > 45s)
        heartbeatCleaner.scheduleAtFixedRate(this::removeDeadPeers, 15, 15, TimeUnit.SECONDS);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[TRACKER] Стартуван на порта " + port + "...");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                clientPool.submit(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("[TRACKER] Грешка при старт: " + e.getMessage());
        }
    }

    private void handleClient(Socket socket) {
        try (socket;
             DataInputStream in = new DataInputStream(socket.getInputStream());
             DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            String rawJson = Protocol_TCP.readJson(in);
            TrackerRequest req = gson.fromJson(rawJson, TrackerRequest.class);
            String clientIp = socket.getInetAddress().getHostAddress();

            TrackerResponse response = processRequest(req, clientIp);
            Protocol_TCP.sendJson(out, gson.toJson(response));

        } catch (Exception e) {
            System.err.println("[TRACKER] Грешка при обработка на клиент: " + e.getMessage());
        }
    }

    private TrackerResponse processRequest(TrackerRequest req, String clientIp) {
        if (req == null || req.type == null) {
            return TrackerResponse.error("Невалидно барање.");
        }

        switch (req.type) {
            case "REGISTER_FILE": {
                FileMetadata meta = req.metadata;
                metadataStore.put(meta.fileId, meta);
                swarmRegistry.computeIfAbsent(meta.fileId, k -> new ConcurrentHashMap<>())
                        .put(req.peerId, new PeerInfo(req.peerId, clientIp, req.peerPort, true, meta.pieceCount));
                System.out.printf("[TRACKER] Регистриран фајл '%s' (ID: %s) од Seeder %s (%s:%d)%n",
                        meta.fileName, meta.fileId, req.peerId, clientIp, req.peerPort);
                return TrackerResponse.ok("Датотеката е успешно регистрирана.");
            }

            case "LIST_FILES": {
                TrackerResponse res = TrackerResponse.ok("Листа на достапни датотеки.");
                res.availableFiles = new ArrayList<>(metadataStore.values());
                return res;
            }

            case "GET_PEERS": {
                FileMetadata meta = metadataStore.get(req.fileId);
                if (meta == null) {
                    return TrackerResponse.error("Датотеката не постои.");
                }
                ConcurrentHashMap<String, PeerInfo> peersMap = swarmRegistry.computeIfAbsent(req.fileId, k -> new ConcurrentHashMap<>());
                // Регистрирај го и новиот Leecher во swarm-от
                peersMap.putIfAbsent(req.peerId, new PeerInfo(req.peerId, clientIp, req.peerPort, false, 0));

                // Врати ги сите други активни јазли за оваа датотека
                List<PeerInfo> activePeers = new ArrayList<>();
                for (PeerInfo p : peersMap.values()) {
                    if (!p.peerId.equals(req.peerId)) {
                        activePeers.add(p);
                    }
                }
                TrackerResponse res = TrackerResponse.ok("Листа на peers.");
                res.metadata = meta;
                res.peers = activePeers;
                return res;
            }

            case "ANNOUNCE": {
                ConcurrentHashMap<String, PeerInfo> peersMap = swarmRegistry.get(req.fileId);
                if (peersMap != null) {
                    PeerInfo info = peersMap.get(req.peerId);
                    if (info != null) {
                        info.completedPieces = req.completedPieces;
                        info.isSeeder = req.isSeeder;
                        info.lastSeen = System.currentTimeMillis();
                    } else {
                        peersMap.put(req.peerId, new PeerInfo(req.peerId, clientIp, req.peerPort, req.isSeeder, req.completedPieces));
                    }
                }
                return TrackerResponse.ok("Прогресот е ажуриран.");
            }

            case "HEARTBEAT": {
                long now = System.currentTimeMillis();
                if (req.activeFiles != null) {
                    for (String fId : req.activeFiles) {
                        ConcurrentHashMap<String, PeerInfo> peersMap = swarmRegistry.get(fId);
                        if (peersMap != null && peersMap.containsKey(req.peerId)) {
                            peersMap.get(req.peerId).lastSeen = now;
                        }
                    }
                }
                return TrackerResponse.ok("Heartbeat примен.");
            }

            default:
                return TrackerResponse.error("Непозната команда: " + req.type);
        }
    }

    private void removeDeadPeers() {
        long now = System.currentTimeMillis();
        long timeoutMs = 45_000; // 45 секунди без heartbeat

        for (Map.Entry<String, ConcurrentHashMap<String, PeerInfo>> entry : swarmRegistry.entrySet()) {
            String fileId = entry.getKey();
            entry.getValue().entrySet().removeIf(peerEntry -> {
                boolean dead = (now - peerEntry.getValue().lastSeen) > timeoutMs;
                if (dead) {
                    System.out.printf("[TRACKER] Отстранет неактивен peer %s од фајл %s%n", peerEntry.getKey(), fileId);
                }
                return dead;
            });
        }
    }

    public static void main(String[] args) {
        new TrackerServer(Protocol_TCP.TRACKER_PORT).start();
    }
}