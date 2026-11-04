
package client;

import model.AuthData;
import model.GameData;

import java.util.List;

public class ClientState {

    private AuthData authData;
    private List<GameData> games;
    private GameData currentGame;
    private String playerColor;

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

    public boolean isLoggedIn() {
        return authData != null;
    }

    public void clear() {
        authData = null;
        games = null;
        currentGame = null;
        playerColor = null;
    }
}
