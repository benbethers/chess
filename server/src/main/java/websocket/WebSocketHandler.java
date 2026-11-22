
package websocket;

import chess.ChessGame;
import com.google.gson.Gson;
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
import websocket.messages.ServerMessage;

public class WebSocketHandler {
    private final ConnectionManager connections;
    private final GameDAO gameDAO;
    private final AuthDAO authDAO;
    private final Gson gson = new Gson();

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
        UserGameCommand command;

        try {
            command = gson.fromJson(commandJson, UserGameCommand.class);

            if (command == null || command.getCommandType() == null) {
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
                case MAKE_MOVE -> throw new DataAccessException(
                        "Move handling requires a move command"
                );
                case LEAVE -> leave(gameID, auth.username());
                case RESIGN -> resign(gameID, auth.username());
            }
        } catch (Exception e) {
            sendError(session, e.getMessage() == null
                    ? "Invalid command"
                    : e.getMessage());
        }
    }

    private void connect(Session session, String username, GameData game) {
        connections.add(game.gameID(), username, session);

        connections.sendToUser(
                game.gameID(),
                username,
                new LoadGameMessage(game.game())
        );

        connections.broadcastExcept(
                game.gameID(),
                username,
                new NotificationMessage(username + " has joined the game.")
        );
    }

    private void leave(int gameID, String username) throws DataAccessException {
        GameData game = gameDAO.getGame(gameID);

        if (game == null) {
            throw new DataAccessException("Game does not exist");
        }

        if (username.equals(game.whiteUsername())) {
            gameDAO.updateGame(new GameData(
                    game.gameID(),
                    null,
                    game.blackUsername(),
                    game.gameName(),
                    game.game()
            ));
        } else if (username.equals(game.blackUsername())) {
            gameDAO.updateGame(new GameData(
                    game.gameID(),
                    game.whiteUsername(),
                    null,
                    game.gameName(),
                    game.game()
            ));
        }

        connections.remove(gameID, username);

        connections.broadcast(
                gameID,
                new NotificationMessage(username + " left the game.")
        );
    }

    private void resign(int gameID, String username) throws DataAccessException {
        GameData game = gameDAO.getGame(gameID);

        if (game == null) {
            throw new DataAccessException("Game does not exist");
        }

        if (!username.equals(game.whiteUsername())
                && !username.equals(game.blackUsername())) {
            throw new DataAccessException("Observers cannot resign");
        }

        connections.broadcast(
                gameID,
                new NotificationMessage(username + " resigned.")
        );
    }

    private void sendError(Session session, String message) {
        try {
            session.getRemote().sendString(
                    gson.toJson(new ErrorMessage(message))
            );
        } catch (Exception ignored) {
        }
    }
}
