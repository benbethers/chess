package ui;

import client.ClientState;
import client.ServerFacade;
import model.GameData;

import java.util.List;
import java.util.Scanner;

public class PostLoginUI {

    private final ServerFacade facade;
    private final ClientState state;
    private final Scanner scanner;
    private final ChessBoardUI chessBoardUI = new ChessBoardUI();

    public PostLoginUI(ServerFacade facade, ClientState state, Scanner scanner) {
        this.facade = facade;
        this.state = state;
        this.scanner = scanner;
    }

    public void run() {
        while (state.isLoggedIn()) {
            System.out.println("\nWelcome, " + state.getAuthData().username() + "!");
            System.out.println("1. List Games");
            System.out.println("2. Create Game");
            System.out.println("3. Join Game");
            System.out.println("4. Logout");
            System.out.println("5. Quit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            try {
                switch (choice) {
                    case "1" -> listGames();
                    case "2" -> createGame();
                    case "3" -> joinGame();
                    case "4" -> logout();
                    case "5" -> {
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void listGames() throws Exception {
        List<GameData> games = facade.listGames(
                state.getAuthData().authToken()
        );

        state.setGames(games);

        System.out.println("\nAvailable Games:");

        if (games.isEmpty()) {
            System.out.println("No games found.");
            return;
        }

        for (int i = 0; i < games.size(); i++) {
            GameData game = games.get(i);

            String white = game.whiteUsername() == null
                    ? "Empty"
                    : game.whiteUsername();

            String black = game.blackUsername() == null
                    ? "Empty"
                    : game.blackUsername();

            System.out.println((i + 1) + ". " + game.gameName());
            System.out.println("   White: " + white);
            System.out.println("   Black: " + black);
        }
    }

    private void createGame() throws Exception {
        System.out.print("Enter a game name: ");
        String gameName = scanner.nextLine();

        int gameID = facade.createGame(
                state.getAuthData().authToken(),
                gameName
        );

        System.out.println("Game created successfully!");
        System.out.println("Game ID: " + gameID);
    }

    private void joinGame() throws Exception {
        List<GameData> games = facade.listGames(
                state.getAuthData().authToken()
        );

        state.setGames(games);

        if (games.isEmpty()) {
            System.out.println("No games available.");
            return;
        }

        System.out.print("Enter the game number: ");
        int gameNumber = Integer.parseInt(scanner.nextLine());

        if (gameNumber < 1 || gameNumber > games.size()) {
            System.out.println("Invalid game number.");
            return;
        }

        GameData selectedGame = games.get(gameNumber - 1);
        int gameID = selectedGame.gameID();

        System.out.print("Enter your color (WHITE or BLACK): ");
        String playerColor = scanner.nextLine().toUpperCase();

        if (!playerColor.equals("WHITE") && !playerColor.equals("BLACK")) {
            System.out.println("Invalid player color.");
            return;
        }

        facade.joinGame(
                state.getAuthData().authToken(),
                gameID,
                playerColor
        );

        List<GameData> games = facade.listGames(
                state.getAuthData().authToken()
        );

        state.setGames(games);

        for (GameData game : games) {
            if (game.gameID() == gameID) {
                state.setCurrentGame(game);
                state.setPlayerColor(playerColor);
                break;
            }
        }

        System.out.println("Successfully joined game!");
        //Display board UI
        chessBoardUI.display(state.getCurrentGame().game());
    }

    private void logout() throws Exception {
        facade.logout(state.getAuthData().authToken());

        state.clear();

        System.out.println("Successfully logged out.");
    }
}
