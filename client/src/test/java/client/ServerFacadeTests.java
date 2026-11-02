package client;

import model.AuthData;
import org.junit.jupiter.api.*;
import server.Server;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ServerFacadeTests {

    private static Server server;
    private static ServerFacade facade;
    private static int port;

    @BeforeAll
    public static void init() {
        server = new Server();
        port = server.run(0);
        System.out.println("Started test HTTP server on " + port);

        facade = new ServerFacade(port);
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    // Clear the test database before every test
    @BeforeEach
    public void clearDatabase() throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/db"))
                .DELETE()
                .build();

        HttpClient.newHttpClient().send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    @Test
    public void registerSuccess() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        Assertions.assertNotNull(auth);
        Assertions.assertEquals("test", auth.username());
        Assertions.assertNotNull(auth.authToken());
    }

    @Test
    public void registerDuplicateUsername() throws Exception {
        facade.register("test", "password", "test@email.com");

        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.register("test", "password", "another@email.com")
        );
    }

    @Test
    public void loginSuccess() throws Exception {
        facade.register("test", "password", "test@email.com");

        AuthData auth = facade.login("test", "password");

        Assertions.assertNotNull(auth);
        Assertions.assertEquals("test", auth.username());
        Assertions.assertNotNull(auth.authToken());
    }

    @Test
    public void loginWrongPassword() throws Exception {
        facade.register("test", "password", "test@email.com");

        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.login("test", "wrongPassword")
        );
    }

    @Test
    public void logoutSuccess() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        Assertions.assertDoesNotThrow(
                () -> facade.logout(auth.authToken())
        );
    }

    @Test
    public void logoutInvalidToken() {
        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.logout("invalidToken")
        );
    }

    @Test
    public void listGamesSuccess() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        facade.createGame(auth.authToken(), "Chess Game");

        var games = facade.listGames(auth.authToken());

        Assertions.assertEquals(1, games.size());
        Assertions.assertEquals("Chess Game", games.get(0).gameName());
    }

    @Test
    public void listGamesInvalidToken() {
        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.listGames("invalidToken")
        );
    }

    @Test
    public void createGameSuccess() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        Assertions.assertDoesNotThrow(
                () -> facade.createGame(auth.authToken(), "Chess Game")
        );
    }

    @Test
    public void createGameInvalidToken() {
        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.createGame("invalidToken", "Chess Game")
        );
    }

    @Test
    public void joinGameSuccess() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        int gameID = facade.createGame(auth.authToken(), "Chess Game");

        AuthData secondUser = facade.register(
                "test2",
                "password",
                "test2@email.com"
        );

        Assertions.assertDoesNotThrow(
                () -> facade.joinGame(secondUser.authToken(), gameID, "WHITE")
        );
    }

    @Test
    public void joinGameInvalidToken() throws Exception {
        AuthData auth = facade.register(
                "test",
                "password",
                "test@email.com"
        );

        int gameID = facade.createGame(auth.authToken(), "Chess Game");

        Assertions.assertThrows(
                RuntimeException.class,
                () -> facade.joinGame("invalidToken", gameID, "WHITE")
        );
    }

    @Test
    public void sampleTest() {
        Assertions.assertTrue(true);
    }
}