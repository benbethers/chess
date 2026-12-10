package ui;

import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import model.GameData;

public final class ChessMoveInput {

    private final ConsoleInput input;

    public ChessMoveInput(ConsoleInput input) {
        this.input = input;
    }

    public ChessMove readMove(GameData game) {
        System.out.print("Enter starting position (example: e2): ");
        ChessPosition startPosition = readPosition(input.readLine());

        System.out.print("Enter ending position (example: e4): ");
        ChessPosition endPosition = readPosition(input.readLine());

        ChessPiece.PieceType promotionPiece = null;
        if (game != null) {
            ChessPiece piece = game.game().getBoard().getPiece(startPosition);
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

        return new ChessMove(startPosition, endPosition, promotionPiece);
    }

    private ChessPosition readPosition(String value) {
        String position = value.trim().toLowerCase();
        if (!position.matches("[a-h][1-8]")) {
            throw new IllegalArgumentException(
                    "Enter a position such as e2 or a7."
            );
        }

        int column = position.charAt(0) - 'a' + 1;
        int row = Character.getNumericValue(position.charAt(1));
        return new ChessPosition(row, column);
    }
}
