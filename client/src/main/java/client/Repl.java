package client;

import ui.PreLoginUI;
import ui.PostLoginUI;

import java.util.Scanner;

public class Repl {

    private final ClientState state;
    private final PreLoginUI preLoginUI;
    private final PostLoginUI postLoginUI;
    private final Scanner scanner;

    public Repl(ServerFacade facade, ClientState state) {
        this.state = state;
        this.scanner = new Scanner(System.in);

        this.preLoginUI = new PreLoginUI(facade, state, scanner);
        this.postLoginUI = new PostLoginUI(facade, state, scanner);
    }

    public void run() {
        while (!state.shouldExit()) {
            if (state.isLoggedIn()) {
                postLoginUI.run();
            } else {
                preLoginUI.run();
            }
        }

        scanner.close();
    }
}
