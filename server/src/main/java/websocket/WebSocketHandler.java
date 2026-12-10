package websocket;

import chess.ChessGame;
import chess.ChessGame.TeamColor;
import chess.ChessMove;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import model.AuthData;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketHandler {

    private final ConnectionManager connections;
    private final GameDAO gameDAO;
    private final AuthDAO authDAO;
    private final Gson gson = new Gson();
    private final Set<Integer> finishedGames = ConcurrentHashMap.newKeySet();

    public WebSocketHandler(
            ConnectionManager connections,
            GameDAO gameDAO,
            AuthDAO authDAO
    ) {
        this.connections = connections;
        this.gameDAO = gameDAO;
        this.authDAO = authDAO;
    }

    public void connect(Session session, String commandJson) {
        handle(session, commandJson);
    }

    public void handle(Session session, String commandJson) {
        try {
            if (commandJson == null || commandJson.isBlank()) {
                throw new DataAccessException("Invalid command");
            }

            JsonObject json = gson.fromJson(commandJson, JsonObject.class);

            if (json == null) {
                throw new DataAccessException("Invalid command");
            }

            UserGameCommand command = gson.fromJson(
                    json,
                    UserGameCommand.class
            );

            if (command == null
                    || command.getCommandType() == null
                    || command.getAuthToken() == null
                    || command.getGameID() == null) {
                throw new DataAccessException("Invalid command");
            }

            AuthData auth = authDAO.getAuth(command.getAuthToken());

            if (auth == null) {
                throw new DataAccessException("Invalid authentication token");
            }

            int gameID = command.getGameID();
            GameData game = gameDAO.getGame(gameID);

            if (game == null) {
                throw new DataAccessException("Game does not exist");
            }

            switch (command.getCommandType()) {
                case CONNECT -> connect(session, auth.username(), game);

                case MAKE_MOVE -> {
                    requireConnection(session, gameID, auth.username());
                    makeMove(auth.username(), game, json);
                }

                case LEAVE -> {
                    requireConnection(session, gameID, auth.username());
                    leave(gameID, auth.username());
                }

                case RESIGN -> {
                    requireConnection(session, gameID, auth.username());
                    resign(gameID, auth.username());
                }
            }

        } catch (Exception e) {
            sendError(
                    session,
                    e.getMessage() == null
                            ? "Invalid command"
                            : e.getMessage()
            );
        }
    }

    private void requireConnection(
            Session session,
            int gameID,
            String username
    ) throws DataAccessException {
        if (!connections.isConnected(gameID, username, session)) {
            throw new DataAccessException(
                    "You are not connected to this game"
            );
        }
    }

    private void connect(
            Session session,
            String username,
            GameData game
    ) {
        int gameID = game.gameID();

        connections.add(gameID, username, session);

        connections.sendToUser(
                gameID,
                username,
                new LoadGameMessage(game.game())
        );

        connections.broadcastExcept(
                gameID,
                username,
                new NotificationMessage(
                        username + " has joined the game."
                )
        );
    }

    private void makeMove(
            String username,
            GameData game,
            JsonObject json
    ) throws Exception {

        int gameID = game.gameID();
        ChessGame chessGame = game.game();

        if (finishedGames.contains(gameID)
                || chessGame.isInCheckmate(chessGame.getTeamTurn())
                || chessGame.isInStalemate(chessGame.getTeamTurn())) {
            throw new DataAccessException("Game is over");
        }

        TeamColor playerColor;

        if (username.equals(game.whiteUsername())) {
            playerColor = TeamColor.WHITE;
        } else if (username.equals(game.blackUsername())) {
            playerColor = TeamColor.BLACK;
        } else {
            throw new DataAccessException(
                    "Observers cannot make moves"
            );
        }

        if (playerColor != chessGame.getTeamTurn()) {
            throw new DataAccessException("It is not your turn");
        }

        if (!json.has("move") || json.get("move").isJsonNull()) {
            throw new DataAccessException("Missing move");
        }

        ChessMove move = gson.fromJson(
                json.get("move"),
                ChessMove.class
        );

        if (move == null
                || move.getStartPosition() == null
                || move.getEndPosition() == null) {
            throw new DataAccessException("Invalid move");
        }

        chessGame.makeMove(move);

        gameDAO.updateGame(new GameData(
                game.gameID(),
                game.whiteUsername(),
                game.blackUsername(),
                game.gameName(),
                chessGame
        ));

        connections.sendToUser(
                gameID,
                username,
                new LoadGameMessage(chessGame)
        );

        connections.broadcastExcept(
                gameID,
                username,
                new LoadGameMessage(chessGame)
        );

        connections.broadcastExcept(
                gameID,
                username,
                new NotificationMessage(username + " made a move.")
        );

        notifyGameStatus(gameID, chessGame);
    }

    private void notifyGameStatus(int gameID, ChessGame chessGame) {
        TeamColor nextTurn = chessGame.getTeamTurn();

        if (chessGame.isInCheckmate(nextTurn)) {
            finishedGames.add(gameID);

            connections.broadcast(
                    gameID,
                    new NotificationMessage(
                            nextTurn + " is in checkmate."
                    )
            );

        } else if (chessGame.isInStalemate(nextTurn)) {
            finishedGames.add(gameID);

            connections.broadcast(
                    gameID,
                    new NotificationMessage(
                            "The game ended in stalemate."
                    )
            );

        } else if (chessGame.isInCheck(nextTurn)) {
            connections.broadcast(
                    gameID,
                    new NotificationMessage(
                            nextTurn + " is in check."
                    )
            );
        }
    }

    private void leave(
            int gameID,
            String username
    ) throws DataAccessException {

        GameData game = gameDAO.getGame(gameID);

        if (game == null) {
            throw new DataAccessException("Game does not exist");
        }

        boolean leavingWhite = username.equals(game.whiteUsername());
        boolean leavingBlack = username.equals(game.blackUsername());
        if (leavingWhite || leavingBlack) {
            gameDAO.updateGame(new GameData(
                    game.gameID(),
                    leavingWhite ? null : game.whiteUsername(),
                    leavingBlack ? null : game.blackUsername(),
                    game.gameName(),
                    game.game()
            ));
        }

        connections.remove(gameID, username);

        connections.broadcast(
                gameID,
                new NotificationMessage(
                        username + " left the game."
                )
        );
    }

    private void resign(
            int gameID,
            String username
    ) throws DataAccessException {

        GameData game = gameDAO.getGame(gameID);

        if (game == null) {
            throw new DataAccessException("Game does not exist");
        }

        if (!username.equals(game.whiteUsername())
                && !username.equals(game.blackUsername())) {
            throw new DataAccessException(
                    "Observers cannot resign"
            );
        }

        if (finishedGames.contains(gameID)
                || game.game().isInCheckmate(game.game().getTeamTurn())
                || game.game().isInStalemate(game.game().getTeamTurn())) {
            throw new DataAccessException("Game is already over");
        }

        finishedGames.add(gameID);

        connections.broadcast(
                gameID,
                new NotificationMessage(username + " resigned.")
        );
    }

    public void handleDisconnect(Session session) {
        connections.removeSession(session);
    }

    public void clearFinishedGames() {
        finishedGames.clear();
    }

    public boolean isFinished(int gameID) {
        return finishedGames.contains(gameID);
    }

    private void sendError(Session session, String message) {
        try {
            if (session != null && session.isOpen()) {
                session.getRemote().sendString(
                        gson.toJson(new ErrorMessage(message))
                );
            }
        } catch (Exception ignored) {
        }
    }
}
