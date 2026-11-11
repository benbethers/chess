package client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import model.AuthData;
import model.GameData;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ServerFacade {

    private final String serverUrl;
    private final HttpClient httpClient;
    private final Gson gson = new Gson();

    public ServerFacade(int port) {
        this.serverUrl = "http://localhost:" + port;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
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
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);

        return gson.fromJson(response.body(), AuthData.class);
    }

    public AuthData login(String username, String password)
            throws Exception {

        var requestBody = gson.toJson(
                Map.of(
                        "username", username,
                        "password", password
                )
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/session"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);

        return gson.fromJson(response.body(), AuthData.class);
    }

    public void logout(String authToken) throws Exception {

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/session"))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", authToken)
                .DELETE()
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);
    }

    public List<GameData> listGames(String authToken) throws Exception {

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/game"))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", authToken)
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);

        JsonObject responseJson = gson.fromJson(
                response.body(),
                JsonObject.class
        );

        Type gameListType = new TypeToken<List<GameData>>() {}.getType();

        return gson.fromJson(
                responseJson.get("games"),
                gameListType
        );
    }

    public int createGame(String authToken, String gameName)
            throws Exception {

        var requestBody = gson.toJson(
                Map.of("gameName", gameName)
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + "/game"))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", authToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);

        JsonObject responseJson = gson.fromJson(
                response.body(),
                JsonObject.class
        );

        return responseJson.get("gameID").getAsInt();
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
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", authToken)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = sendRequest(request);
        checkResponse(response);
    }

    private HttpResponse<String> sendRequest(HttpRequest request)
            throws Exception {

        try {
            return httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

        } catch (HttpTimeoutException e) {
            throw new Exception(
                    "The server did not respond. Please try again."
            );

        } catch (ConnectException e) {
            throw new Exception(
                    "Cannot connect to the chess server. Make sure it is running."
            );

        } catch (IOException e) {
            throw new Exception(
                    "A communication error occurred with the server. Please try again."
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new Exception(
                    "The request was interrupted. Please try again."
            );
        }
    }

    private void checkResponse(HttpResponse<String> response)
            throws Exception {

        int status = response.statusCode();

        if (status >= 200 && status < 300) {
            return;
        }

        try {
            JsonObject errorJson = gson.fromJson(
                    response.body(),
                    JsonObject.class
            );

            if (errorJson != null && errorJson.has("message")) {
                String message = errorJson.get("message").getAsString();

                if (message.startsWith("Error: ")) {
                    message = message.substring(7);
                }

                throw new Exception(message);
            }

        } catch (com.google.gson.JsonSyntaxException ignored) {}

        throw new Exception(
                "The request failed. Please try again."
        );
    }
}