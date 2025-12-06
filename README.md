# P2P Chat (Java)

Simple peer-to-peer chat in Java. This is a console application where each instance listens on a port and can connect to other peers. Messages typed in one peer are broadcast to all connected peers.

Quick start (Windows PowerShell):

1. Build:

```powershell
cd "c:\Users\said2\OneDrive\Documents\FAC\SID\project-sid-1-java"
mvn clean package
```

2. Run two peers locally (example):

```powershell
# Terminal 1: listen on 5000
java -jar target\p2p-chat-1.0.0-jar-with-dependencies.jar 5000

# Terminal 2: listen on 5001 and connect to peer at localhost:5000
java -jar target\p2p-chat-1.0.0-jar-with-dependencies.jar 5001 localhost:5000
```

Usage:

```text
java -jar p2p-chat-1.0.0-jar-with-dependencies.jar <listeningPort> [peerHost:peerPort ...]
```

In the console you can type messages. To connect to a new peer at runtime use:

```
/connect host:port
```

To exit, press Ctrl+C.
