package client;

import model.AuthData;
import model.GameData;

import java.util.List;

public class ClientState {

    private AuthData authData;
    private List<GameData> games;
    private volatile GameData currentGame;
    private String playerColor;
    private WebSocketClient webSocketClient;
    private boolean shouldExit = false;

    public AuthData getAuthData() {
        return authData;
    }

    public void setAuthData(AuthData authData) {
        this.authData = authData;
    }

    public List<GameData> getGames() {
        return games;
    }

    public void setGames(List<GameData> games) {
        this.games = games;
    }

    public GameData getCurrentGame() {
        return currentGame;
    }

    public void setCurrentGame(GameData currentGame) {
        this.currentGame = currentGame;
    }

    public String getPlayerColor() {
        return playerColor;
    }

    public void setPlayerColor(String playerColor) {
        this.playerColor = playerColor;
    }

    public WebSocketClient getWebSocketClient() {
        return webSocketClient;
    }

    public void setWebSocketClient(WebSocketClient webSocketClient) {
        this.webSocketClient = webSocketClient;
    }

    public boolean isLoggedIn() {
        return authData != null;
    }

    public boolean isInGame() {
        return currentGame != null && webSocketClient != null;
    }

    public boolean shouldExit() {
        return shouldExit;
    }

    public void setShouldExit(boolean shouldExit) {
        this.shouldExit = shouldExit;
    }

    public void clearCurrentGame() {
        if (webSocketClient != null) {
            webSocketClient.disconnect();
        }

        currentGame = null;
        playerColor = null;
        webSocketClient = null;
    }

    public void clear() {
        clearCurrentGame();

        authData = null;
        games = null;
    }
}
