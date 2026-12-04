package client;

import chess.ChessGame;
import chess.ChessMove;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;

public class WebSocketClient implements WebSocket.Listener {

    private final Gson gson = new Gson();
    private final int port;

    private volatile WebSocket webSocket;
    private String authToken;
    private int gameID;

    private Consumer<ChessGame> gameHandler = game -> {};
    private Consumer<String> notificationHandler = message -> {};
    private Consumer<String> errorHandler = message -> {};

    private final StringBuilder messageBuffer = new StringBuilder();

    public WebSocketClient(int port) {
        this.port = port;
    }

    public void setGameHandler(Consumer<ChessGame> handler) {
        this.gameHandler = handler;
    }

    public void setNotificationHandler(Consumer<String> handler) {
        this.notificationHandler = handler;
    }

    public void setErrorHandler(Consumer<String> handler) {
        this.errorHandler = handler;
    }

    public void connect(String authToken, int gameID) throws Exception {
        this.authToken = authToken;
        this.gameID = gameID;

        URI uri = URI.create("ws://localhost:" + port + "/ws");

        HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(uri, this)
                .join();

        sendCommand("CONNECT", null);
    }

    public void makeMove(ChessMove move) {
        if (move == null) {
            errorHandler.accept("Invalid move.");
            return;
        }

        sendCommand("MAKE_MOVE", move);
    }

    public void leave() {
        sendCommand("LEAVE", null);
    }

    public void resign() {
        sendCommand("RESIGN", null);
    }

    private void sendCommand(String commandType, ChessMove move) {
        WebSocket currentSocket = webSocket;

        if (currentSocket == null || currentSocket.isOutputClosed()) {
            errorHandler.accept("WebSocket is not connected.");
            return;
        }

        JsonObject command = new JsonObject();

        command.addProperty("commandType", commandType);
        command.addProperty("authToken", authToken);
        command.addProperty("gameID", gameID);

        if (move != null) {
            command.add("move", gson.toJsonTree(move));
        }

        currentSocket.sendText(gson.toJson(command), true)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        errorHandler.accept(
                                error.getMessage() == null
                                        ? "Could not send WebSocket command."
                                        : error.getMessage()
                        );
                    }
                });
    }

    @Override
    public void onOpen(WebSocket webSocket) {
        this.webSocket = webSocket;
        webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(
            WebSocket webSocket,
            CharSequence data,
            boolean last
    ) {
        synchronized (messageBuffer) {
            messageBuffer.append(data);

            if (last) {
                handleMessage(messageBuffer.toString());
                messageBuffer.setLength(0);
            }
        }

        webSocket.request(1);
        return null;
    }

    private void handleMessage(String json) {
        try {
            JsonObject message = gson.fromJson(json, JsonObject.class);

            if (message == null
                    || !message.has("serverMessageType")
                    || message.get("serverMessageType").isJsonNull()) {
                errorHandler.accept("Invalid server message.");
                return;
            }

            String type = message.get("serverMessageType").getAsString();

            switch (type) {
                case "LOAD_GAME" -> {
                    if (!message.has("game") || message.get("game").isJsonNull()) {
                        errorHandler.accept("Server sent an invalid game.");
                        return;
                    }

                    ChessGame game = gson.fromJson(
                            message.get("game"),
                            ChessGame.class
                    );

                    if (game == null) {
                        errorHandler.accept("Could not load game.");
                        return;
                    }

                    gameHandler.accept(game);
                }

                case "NOTIFICATION" -> {
                    String notification = message.has("message")
                            && !message.get("message").isJsonNull()
                            ? message.get("message").getAsString()
                            : "";

                    notificationHandler.accept(notification);
                }

                case "ERROR" -> {
                    String error = message.has("errorMessage")
                            && !message.get("errorMessage").isJsonNull()
                            ? message.get("errorMessage").getAsString()
                            : "Unknown server error.";

                    errorHandler.accept(error);
                }

                default -> errorHandler.accept(
                        "Unknown server message type: " + type
                );
            }

        } catch (Exception e) {
            errorHandler.accept("Could not process server message.");
        }
    }

    @Override
    public CompletionStage<?> onClose(
            WebSocket webSocket,
            int statusCode,
            String reason
    ) {
        if (this.webSocket == webSocket) {
            this.webSocket = null;
        }

        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        if (this.webSocket == webSocket) {
            this.webSocket = null;
        }

        errorHandler.accept(
                error.getMessage() == null
                        ? "WebSocket connection error."
                        : error.getMessage()
        );
    }

    public void disconnect() {
        WebSocket currentSocket = webSocket;
        webSocket = null;

        if (currentSocket != null) {
            try {
                currentSocket.sendClose(
                        WebSocket.NORMAL_CLOSURE,
                        "Client disconnected"
                ).whenComplete((result, error) -> {
                    if (error != null) {
                        currentSocket.abort();
                    }
                });
            } catch (Exception e) {
                currentSocket.abort();
            }
        }
    }
}
