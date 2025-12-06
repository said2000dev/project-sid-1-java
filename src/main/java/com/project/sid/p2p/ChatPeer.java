package com.project.sid.p2p;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/**
 * Simple P2P chat peer.
 * Usage: java -jar p2p-chat.jar <listeningPort> [peerHost:peerPort ...]
 */
public class ChatPeer {

    private final int port;
    private final List<Connection> peers = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean running = true;

    public ChatPeer(int port) {
        this.port = port;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: java -jar p2p-chat.jar <listeningPort> [peerHost:peerPort ...]");
            return;
        }

        int port = Integer.parseInt(args[0]);
        ChatPeer peer = new ChatPeer(port);

        // connect to bootstrap peers
        if (args.length > 1) {
            for (int i = 1; i < args.length; i++) {
                String spec = args[i];
                String[] parts = spec.split(":");
                if (parts.length == 2) {
                    String host = parts[0];
                    int p = Integer.parseInt(parts[1]);
                    peer.connectToPeer(host, p);
                }
            }
        }

        // start server accept thread
        Thread server = new Thread(() -> {
            try (ServerSocket ss = new ServerSocket(port)) {
                log("Listening on port " + port);
                while (peer.running) {
                    Socket s = ss.accept();
                    peer.addConnection(s);
                }
            } catch (IOException e) {
                if (peer.running) {
                    System.err.println("Server socket error: " + e.getMessage());
                }
            }
        }, "Server-Accept-Thread");
        server.setDaemon(true);
        server.start();

        // console input loop
        Scanner scanner = new Scanner(System.in);
        log("Type messages to broadcast. Use '/connect host:port' to add peers.");
        while (true) {
            if (!scanner.hasNextLine()) break;
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("/connect ")) {
                String spec = line.substring("/connect ".length()).trim();
                String[] parts = spec.split(":");
                if (parts.length == 2) {
                    try {
                        String host = parts[0];
                        int p = Integer.parseInt(parts[1]);
                        peer.connectToPeer(host, p);
                    } catch (NumberFormatException nfe) {
                        System.out.println("Invalid port in /connect command.");
                    }
                } else {
                    System.out.println("Invalid /connect format. Use host:port");
                }
                continue;
            }
            peer.broadcastMessage(line);
        }
    }

    private void addConnection(Socket s) throws IOException {
        Connection c = new Connection(s);
        peers.add(c);
        Thread reader = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
                String rline;
                while ((rline = in.readLine()) != null) {
                    System.out.println("[peer] " + rline);
                }
            } catch (IOException e) {
                // peer disconnected
            } finally {
                removeConnection(c);
            }
        }, "Peer-Reader-" + s.getRemoteSocketAddress());
        reader.setDaemon(true);
        reader.start();
        log("Connected: " + s.getRemoteSocketAddress());
    }

    private void removeConnection(Connection c) {
        try {
            c.socket.close();
        } catch (IOException ignored) {
        }
        peers.remove(c);
        log("Disconnected: " + c.socket.getRemoteSocketAddress());
    }

    private void connectToPeer(String host, int port) {
        new Thread(() -> {
            try {
                Socket s = new Socket(host, port);
                addConnection(s);
            } catch (IOException e) {
                System.err.println("Could not connect to " + host + ":" + port + " -> " + e.getMessage());
            }
        }, "Connector-" + host + ":" + port).start();
    }

    private void broadcastMessage(String msg) {
        String stamped = timeStamp() + " " + msg;
        synchronized (peers) {
            for (Connection c : new ArrayList<>(peers)) {
                try {
                    PrintWriter out = c.writer;
                    out.println(stamped);
                    out.flush();
                } catch (Exception e) {
                    removeConnection(c);
                }
            }
        }
        System.out.println("[you] " + stamped);
    }

    private static String timeStamp() {
        return DateTimeFormatter.ofPattern("HH:mm:ss").format(LocalDateTime.now());
    }

    private static void log(String s) {
        System.out.println("[info] " + s);
    }

    private static class Connection {
        final Socket socket;
        final PrintWriter writer;

        Connection(Socket socket) throws IOException {
            this.socket = socket;
            this.writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        }
    }
}
