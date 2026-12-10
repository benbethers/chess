package client;

import ui.PreLoginUI;
import ui.PostLoginUI;
import ui.ConsoleInput;

public class Repl {

    private final ClientState state;
    private final PreLoginUI preLoginUI;
    private final PostLoginUI postLoginUI;
    private final ConsoleInput input;

    public Repl(ServerFacade facade, ClientState state) {
        this.state = state;
        this.input = new ConsoleInput(System.in);

        this.preLoginUI = new PreLoginUI(facade, state, input);
        this.postLoginUI = new PostLoginUI(facade, state, input);
    }

    public void run() {
        while (!state.shouldExit()) {
            if (state.isLoggedIn()) {
                postLoginUI.run();
            } else {
                preLoginUI.run();
            }
        }

        input.close();
    }
}
