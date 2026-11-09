package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;

public class ChessBoardUI {

    public void display(ChessGame game) {
        ChessBoard board = game.getBoard();

        System.out.println("\n  a b c d e f g h");

        for (int row = 0; row < 8; row++) {
            System.out.print((8 - row) + " ");

            for (int col = 0; col < 8; col++) {
                ChessPiece piece = board.getPiece(
                        new chess.ChessPosition(8 - row, col + 1)
                );

                if (piece == null) {
                    System.out.print("- ");
                } else {
                    System.out.print(getSymbol(piece) + " ");
                }
            }

            System.out.println((8 - row));
        }

        System.out.println("  a b c d e f g h\n");
    }

    private String getSymbol(ChessPiece piece) {
        return switch (piece.getPieceType()) {
            case KING -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♔" : "♚";
            case QUEEN -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♕" : "♛";
            case ROOK -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♖" : "♜";
            case BISHOP -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♗" : "♝";
            case KNIGHT -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♘" : "♞";
            case PAWN -> piece.getTeamColor() == ChessGame.TeamColor.WHITE ? "♙" : "♟";
        };
    }
}
