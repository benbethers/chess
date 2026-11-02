package client;

import com.google.gson.JsonObject;
import model.AuthData;
import model.GameData;
import java.net.URI;
import java.util.Map;
import java.util.List;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

public class ServerFacade {

    private final String serverUrl;
    private final HttpClient httpClient;
    private final Gson gson = new Gson();

    public ServerFacade(int port) {
        this.serverUrl = "http://localhost:" + port;
        this.httpClient = HttpClient.newHttpClient();
    }

    public AuthData register(String username, String password, String email)
            throws Exception {

        var requestBody = gson.toJson(
                Map.of(
                        "username", username,
                        "password", password,
                        "email", email
                )
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/user"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Registration failed");
        }

        return gson.fromJson(response.body(), AuthData.class);
    }

    public AuthData login(String username, String password) throws Exception {

        var requestBody = gson.toJson(
                Map.of(
                        "username", username,
                        "password", password
                )
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/session"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Login failed");
        }

        return gson.fromJson(response.body(), AuthData.class);
    }

    public void logout(String authToken) throws Exception {

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/session"))
                .header("Authorization", authToken)
                .DELETE()
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Logout failed");
        }
    }

    public List<GameData> listGames(String authToken) throws Exception {

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/game"))
                .header("Authorization", authToken)
                .GET()
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Unable to list games");
        }

        var result = gson.fromJson(response.body(), JsonObject.class);

        return gson.fromJson(
                result.getAsJsonArray("games"),
                new TypeToken<List<GameData>>() {}.getType()
        );
    }

    public int createGame(String authToken, String gameName) throws Exception {

        var requestBody = gson.toJson(
                Map.of("gameName", gameName)
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/game"))
                .header("Authorization", authToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Unable to create game");
        }

        JsonObject result = gson.fromJson(response.body(), JsonObject.class);
        return result.get("gameID").getAsInt();
    }

    public void joinGame(String authToken, int gameID, String playerColor)
            throws Exception {

        var requestBody = gson.toJson(
                Map.of(
                        "gameID", gameID,
                        "playerColor", playerColor
                )
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/game"))
                .header("Authorization", authToken)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        var response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Unable to join game");
        }
    }
}