package client;

import ui.PreLoginUI;
import ui.PostLoginUI;

import java.util.Scanner;

public class Repl {

    private final ClientState state;
    private final PreLoginUI preLoginUI;
    private final PostLoginUI postLoginUI;
    private final Scanner scanner;

    private boolean running = true;

    public Repl(ServerFacade facade, ClientState state) {
        this.state = state;
        this.scanner = new Scanner(System.in);

        this.preLoginUI = new PreLoginUI(facade, state, scanner);
        this.postLoginUI = new PostLoginUI(facade, state, scanner);
    }

    public void run() {
        while (running) {
            if (state.isLoggedIn()) {
                postLoginUI.run();
            } else {
                preLoginUI.run();
            }

            // If the user logged out, return to the pre-login UI.
            // If the user quit, stop the REPL.
            if (!state.isLoggedIn()) {
                running = false;
            }
        }

        scanner.close();
    }
}
