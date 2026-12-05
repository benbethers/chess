
package websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConnectionManager {
    private final ConcurrentMap<Integer, ConcurrentMap<String, Session>> connections =
            new ConcurrentHashMap<>();

    public void add(int gameID, String username, Session session) {
        connections.computeIfAbsent(gameID, id -> new ConcurrentHashMap<>())
                .put(username, session);
    }

    public void remove(int gameID, String username) {
        ConcurrentMap<String, Session> gameConnections = connections.get(gameID);

        if (gameConnections != null) {
            gameConnections.remove(username);

            if (gameConnections.isEmpty()) {
                connections.remove(gameID, gameConnections);
            }
        }
    }

    public boolean isConnected(
            int gameID,
            String username,
            Session session
    ) {
        ConcurrentMap<String, Session> gameConnections = connections.get(gameID);

        return gameConnections != null
                && gameConnections.get(username) == session;
    }

    public void removeSession(Session session) {
        if (session == null) {
            return;
        }

        for (var gameEntry : connections.entrySet()) {
            ConcurrentMap<String, Session> gameConnections = gameEntry.getValue();

            for (var userEntry : gameConnections.entrySet()) {
                if (userEntry.getValue() == session) {
                    gameConnections.remove(userEntry.getKey(), session);
                }
            }

            if (gameConnections.isEmpty()) {
                connections.remove(gameEntry.getKey(), gameConnections);
            }
        }
    }

    public void sendToUser(int gameID, String username, ServerMessage message) {
        ConcurrentMap<String, Session> gameConnections = connections.get(gameID);

        if (gameConnections == null) {
            return;
        }

        Session session = gameConnections.get(username);

        if (session != null && session.isOpen()) {
            send(session, message);
        }
    }

    public void broadcast(int gameID, ServerMessage message) {
        ConcurrentMap<String, Session> gameConnections = connections.get(gameID);

        if (gameConnections == null) {
            return;
        }

        for (Session session : gameConnections.values()) {
            if (session.isOpen()) {
                send(session, message);
            }
        }
    }

    public void broadcastExcept(
            int gameID,
            String excludedUsername,
            ServerMessage message
    ) {
        ConcurrentMap<String, Session> gameConnections = connections.get(gameID);

        if (gameConnections == null) {
            return;
        }

        for (var entry : gameConnections.entrySet()) {
            if (!entry.getKey().equals(excludedUsername)
                    && entry.getValue().isOpen()) {
                send(entry.getValue(), message);
            }
        }
    }

    private void send(Session session, ServerMessage message) {
        try {
            session.getRemote().sendString(
                    new com.google.gson.Gson().toJson(message)
            );
        } catch (IOException e) {
            try {
                session.close();
            } catch (Exception ignored) {
            }
        }
    }
}
