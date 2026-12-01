package chess.console;

import chess.model.Color;

/**
 * Точка входа в консольное приложение.
 */
public class Main {

    public static void main(String[] args) {
        Color botColor = null;

        if (args.length > 0) {
            if ("--bot-white".equalsIgnoreCase(args[0])) {
                botColor = Color.WHITE;
            } else if ("--bot-black".equalsIgnoreCase(args[0])) {
                botColor = Color.BLACK;
            }
        }

        ChessConsole console = new ChessConsole(
                new java.util.Scanner(System.in),
                botColor
        );

        console.run();
    }
}