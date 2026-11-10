package client;

public class ClientMain {
    public static void main(String[] args) {
        ServerFacade facade = new ServerFacade(8080);
        ClientState state = new ClientState();

        Repl repl = new Repl(facade, state);
        repl.run();
    }
}