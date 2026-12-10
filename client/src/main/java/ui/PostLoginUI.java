package ui;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import client.ClientState;
import client.ServerFacade;
import client.WebSocketClient;
import model.GameData;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

public class PostLoginUI {

    private final ServerFacade facade;
    private final ClientState state;
    private final ConsoleInput input;
    private final ChessBoardUI chessBoardUI = new ChessBoardUI();
    private final AtomicBoolean awaitingMoveUpdate = new AtomicBoolean();

    public PostLoginUI(
            ServerFacade facade,
            ClientState state,
            ConsoleInput input
    ) {
        this.facade = facade;
        this.state = state;
        this.input = input;
    }

    public void run() {
        while (state.isLoggedIn()) {
            System.out.println("\nWelcome, " + state.getAuthData().username() + "!");
            System.out.println("1. Help");
            System.out.println("2. List Games");
            System.out.println("3. Create Game");
            System.out.println("4. Play Game");
            System.out.println("5. Observe Game");
            System.out.println("6. Logout");
            System.out.println("7. Quit");
            System.out.print("Choose an option: ");

            String choice = input.readLine();

            try {
                switch (choice) {
                    case "1" -> help();
                    case "2" -> listGames();
                    case "3" -> createGame();
                    case "4" -> joinGame();
                    case "5" -> observeGame();
                    case "6" -> logout();
                    case "7" -> {
                        state.setShouldExit(true);
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void help() {
        System.out.println("\nAvailable Commands:");
        System.out.println("1. Help - Display available commands");
        System.out.println("2. List Games - Display all available games");
        System.out.println("3. Create Game - Create a new chess game");
        System.out.println("4. Play Game - Join a game as White or Black");
        System.out.println("5. Observe Game - View a game without joining");
        System.out.println("6. Logout - Log out of your account");
        System.out.println("7. Quit - Exit the application");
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
        String gameName = input.readLine();

        facade.createGame(
                state.getAuthData().authToken(),
                gameName
        );

        System.out.println("Game created successfully!");
    }

    private void joinGame() throws Exception {
        listGames();

        List<GameData> games = state.getGames();

        if (games == null || games.isEmpty()) {
            return;
        }

        System.out.print("Enter the game number: ");
        int gameNumber;

        try {
            gameNumber = Integer.parseInt(input.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return;
        }

        if (gameNumber < 1 || gameNumber > games.size()) {
            System.out.println("Invalid game number.");
            return;
        }

        GameData selectedGame = games.get(gameNumber - 1);
        String username = state.getAuthData().username();

        String playerColor = null;

        if (username.equals(selectedGame.whiteUsername())) {
            playerColor = "WHITE";
        } else if (username.equals(selectedGame.blackUsername())) {
            playerColor = "BLACK";
        }

        boolean rejoining = playerColor != null;

        if (playerColor == null) {
            System.out.print("Enter your color (WHITE or BLACK): ");
            playerColor = input.readLine().trim().toUpperCase();

            if (!playerColor.equals("WHITE") && !playerColor.equals("BLACK")) {
                System.out.println("Invalid player color.");
                return;
            }
        } else {
            System.out.println("Rejoining as " + playerColor + "!");
        }

        if (!rejoining) {
            facade.joinGame(
                    state.getAuthData().authToken(),
                    selectedGame.gameID(),
                    playerColor
            );
        }

        List<GameData> updatedGames = facade.listGames(
                state.getAuthData().authToken()
        );

        state.setGames(updatedGames);

        GameData joinedGame = null;

        for (GameData game : updatedGames) {
            if (game.gameID() == selectedGame.gameID()) {
                joinedGame = game;
                break;
            }
        }

        if (joinedGame == null) {
            System.out.println("Joined game, but could not reload its information.");
            return;
        }

        state.setCurrentGame(joinedGame);
        state.setPlayerColor(playerColor);

        System.out.println("Successfully joined game!");

        connectToGame(joinedGame.gameID(), playerColor, true, false);
        gameplayLoop(true);
    }

    private void observeGame() throws Exception {
        listGames();

        List<GameData> games = state.getGames();

        if (games == null || games.isEmpty()) {
            return;
        }

        System.out.print("Enter the game number to observe: ");
        int gameNumber;

        try {
            gameNumber = Integer.parseInt(input.readLine());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return;
        }

        if (gameNumber < 1 || gameNumber > games.size()) {
            System.out.println("Invalid game number.");
            return;
        }

        GameData selectedGame = games.get(gameNumber - 1);

        state.setCurrentGame(selectedGame);
        state.setPlayerColor("WHITE");

        System.out.println("Observing " + selectedGame.gameName() + "!");

        connectToGame(selectedGame.gameID(), "WHITE", false, false);
        gameplayLoop(false);
    }

    private void connectToGame(
            int gameID,
            String boardColor,
            boolean isPlayer,
            boolean refreshMenuOnConnect
    ) throws Exception {
        WebSocketClient currentClient = state.getWebSocketClient();

        if (currentClient != null) {
            currentClient.disconnect();
        }

        WebSocketClient newClient = new WebSocketClient(8080);
        CompletableFuture<Void> initialGameLoaded = new CompletableFuture<>();
        awaitingMoveUpdate.set(false);

        newClient.setGameHandler(game -> {
            GameData currentGame = state.getCurrentGame();

            if (currentGame != null) {
                GameData updatedGame = new GameData(
                        currentGame.gameID(),
                        currentGame.whiteUsername(),
                        currentGame.blackUsername(),
                        currentGame.gameName(),
                        game
                );

                state.setCurrentGame(updatedGame);
            }

            awaitingMoveUpdate.set(false);
            chessBoardUI.display(game, boardColor);
            if (initialGameLoaded.isDone() || refreshMenuOnConnect) {
                displayGameCommands(isPlayer, false);
            }
            initialGameLoaded.complete(null);
        });

        newClient.setNotificationHandler(message -> {
            System.out.println("\n" + message);
            if (message.endsWith(" resigned.") && isCurrentUserPlayer()) {
                System.out.println("Game ended. Returning to the menu.");
                state.clearCurrentGame();
            }
            System.out.flush();
        });

        newClient.setErrorHandler(message -> {
            if (!initialGameLoaded.isDone()) {
                initialGameLoaded.completeExceptionally(
                        new IllegalStateException(message)
                );
            } else {
                if (!message.equals("It is not your turn")) {
                    awaitingMoveUpdate.set(false);
                }
                System.out.println("\nError: " + message);
            }
        });

        state.setWebSocketClient(newClient);

        newClient.connect(
                state.getAuthData().authToken(),
                gameID
        );

        try {
            initialGameLoaded.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new Exception(e.getCause().getMessage(), e.getCause());
        } catch (TimeoutException e) {
            throw new Exception("Timed out waiting for the game board.", e);
        }
    }

    private void gameplayLoop(boolean isPlayer) {
        while (state.getCurrentGame() != null) {
            displayGameCommands(isPlayer, true);
            String choice = null;
            while (choice == null && state.getCurrentGame() != null) {
                choice = input.pollLine(250, TimeUnit.MILLISECONDS);
            }

            if (state.getCurrentGame() == null) {
                return;
            }
            choice = choice.trim();

            WebSocketClient webSocket = reconnectIfNeeded(isPlayer);

            if (webSocket == null || !webSocket.isConnected()) {
                System.out.println("WebSocket connection is unavailable.");
                return;
            }

            if (isPlayer) {
                switch (choice) {
                    case "1" -> makeMove();
                    case "2" -> {
                        webSocket.resign();
                        System.out.println("You resigned from the game.");
                        return;
                    }
                    case "3" -> {
                        webSocket.leave();
                        state.setCurrentGame(null);
                        state.setPlayerColor(null);
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } else {
                if (choice.equals("1")) {
                    webSocket.leave();
                    state.setCurrentGame(null);
                    state.setPlayerColor(null);
                    return;
                }

                System.out.println("Invalid option.");
            }
        }
    }

    private void displayGameCommands(boolean isPlayer, boolean showPrompt) {
        boolean canMove = isPlayer && canPlayerMove();

        System.out.println("\nGame Commands:");

        if (isPlayer) {
            System.out.println(canMove ? "1. Move" : "1. Move (unavailable)");
            if (!canMove) {
                System.out.println(moveWaitMessage());
            }
            System.out.println("2. Resign");
            System.out.println("3. Leave Game");
        } else {
            System.out.println("1. Leave Game");
        }

        if (showPrompt) {
            System.out.print("Choose an option: ");
        }
    }

    private WebSocketClient reconnectIfNeeded(boolean isPlayer) {
        WebSocketClient currentClient = state.getWebSocketClient();
        if (currentClient != null && currentClient.isConnected()) {
            return currentClient;
        }

        GameData currentGame = state.getCurrentGame();
        if (currentGame == null) {
            return null;
        }

        try {
            System.out.println("Game connection lost. Reconnecting...");
            connectToGame(
                    currentGame.gameID(),
                    state.getPlayerColor(),
                    isPlayer,
                    true
            );
            return state.getWebSocketClient();
        } catch (Exception e) {
            System.out.println("Could not reconnect: " + e.getMessage());
            return null;
        }
    }

    private void makeMove() {
        if (!canPlayerMove()) {
            System.out.println(moveWaitMessage());
            return;
        }

        try {
            System.out.print("Enter starting position (example: e2): ");
            ChessPosition startPosition = readPosition(input.readLine());

            System.out.print("Enter ending position (example: e4): ");
            ChessPosition endPosition = readPosition(input.readLine());

            ChessPiece.PieceType promotionPiece = null;

            GameData currentGame = state.getCurrentGame();

            if (currentGame != null) {
                ChessPiece piece = currentGame.game().getBoard().getPiece(startPosition);

                if (piece != null
                        && piece.getPieceType() == ChessPiece.PieceType.PAWN
                        && (endPosition.getRow() == 1 || endPosition.getRow() == 8)) {

                    System.out.print("Promote to (QUEEN, ROOK, BISHOP, KNIGHT): ");
                    String promotion = input.readLine().trim().toUpperCase();

                    promotionPiece = switch (promotion) {
                        case "QUEEN" -> ChessPiece.PieceType.QUEEN;
                        case "ROOK" -> ChessPiece.PieceType.ROOK;
                        case "BISHOP" -> ChessPiece.PieceType.BISHOP;
                        case "KNIGHT" -> ChessPiece.PieceType.KNIGHT;
                        default -> throw new IllegalArgumentException("Invalid promotion piece.");
                    };
                }
            }

            ChessMove move = new ChessMove(
                    startPosition,
                    endPosition,
                    promotionPiece
            );

            WebSocketClient webSocket = reconnectIfNeeded(true);
            if (webSocket == null || !webSocket.isConnected()) {
                System.out.println("WebSocket connection is unavailable.");
                awaitingMoveUpdate.set(false);
                return;
            }

            if (!canPlayerMove()) {
                System.out.println(moveWaitMessage());
                return;
            }

            awaitingMoveUpdate.set(true);
            if (webSocket.makeMove(move)) {
                System.out.println("Move sent to server.");
            } else {
                awaitingMoveUpdate.set(false);
            }

        } catch (IllegalArgumentException e) {
            System.out.println("Invalid move input: " + e.getMessage());
        }
    }

    private boolean canPlayerMove() {
        GameData currentGame = state.getCurrentGame();
        String playerColor = state.getPlayerColor();

        return !awaitingMoveUpdate.get()
                && currentGame != null
                && playerColor != null
                && currentGame.game().getTeamTurn().name().equals(playerColor);
    }

    private boolean isCurrentUserPlayer() {
        GameData currentGame = state.getCurrentGame();
        if (currentGame == null || state.getAuthData() == null) {
            return false;
        }

        String username = state.getAuthData().username();
        return username.equals(currentGame.whiteUsername())
                || username.equals(currentGame.blackUsername());
    }

    private String moveWaitMessage() {
        return awaitingMoveUpdate.get()
                ? "Waiting for the game to update."
                : "It is not your turn yet.";
    }

    private ChessPosition readPosition(String input) {
        input = input.trim().toLowerCase();

        if (!input.matches("[a-h][1-8]")) {
            throw new IllegalArgumentException(
                    "Enter a position such as e2 or a7."
            );
        }

        int column = input.charAt(0) - 'a' + 1;
        int row = Character.getNumericValue(input.charAt(1));

        return new ChessPosition(row, column);
    }

    private void logout() throws Exception {
        WebSocketClient currentClient = state.getWebSocketClient();

        if (currentClient != null) {
            currentClient.disconnect();
        }

        facade.logout(state.getAuthData().authToken());
        state.clear();

        System.out.println("Successfully logged out.");
    }
}
