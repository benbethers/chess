package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

public class ChessBoardUI {

    public void display(ChessGame game, String playerColor) {
        ChessBoard board = game.getBoard();
        boolean isBlack = playerColor.equals("BLACK");

        System.out.println();

        if (isBlack) {
            System.out.println("  h g f e d c b a");
        } else {
            System.out.println("  a b c d e f g h");
        }

        for (int row = 0; row < 8; row++) {
            int boardRow = isBlack ? row + 1 : 8 - row;
            System.out.print(boardRow + " ");

            for (int col = 0; col < 8; col++) {
                int boardCol = isBlack ? 8 - col : col + 1;

                ChessPiece piece = board.getPiece(
                        new ChessPosition(boardRow, boardCol)
                );

                boolean lightSquare = (boardRow + boardCol) % 2 == 1;

                String background = lightSquare ? "\u001B[48;2;255;255;255m" : "\u001B[48;2;0;0;0m";

                String symbol = "  ";

                if (piece != null) {
                    symbol = getSymbol(piece);

                    if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
                        symbol = "\u001B[31m" + symbol;
                    } else {
                        symbol = "\u001B[34m" + symbol;
                    }

                    symbol += " ";
                }

                System.out.print(background + symbol + "\u001B[0m");
            }

            System.out.println(" " + boardRow);
        }

        if (isBlack) {
            System.out.println("  h g f e d c b a");
        } else {
            System.out.println("  a b c d e f g h");
        }

        System.out.println();
    }

    private String getSymbol(ChessPiece piece) {
        return switch (piece.getPieceType()) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            case PAWN -> "P";
        };
    }
}