package ui;

import model.AuthData;
import client.ClientState;
import client.ServerFacade;

import java.util.Scanner;

public class PreLoginUI {

    private final ServerFacade facade;
    private final ClientState state;
    private final Scanner scanner;

    public PreLoginUI(ServerFacade facade, ClientState state, Scanner scanner) {
        this.facade = facade;
        this.state = state;
        this.scanner = scanner;
    }

    public void run() {
        while (!state.isLoggedIn()) {
            System.out.println("\nWelcome to Chess!");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Quit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            try {
                switch (choice) {
                    case "1" -> login();
                    case "2" -> register();
                    case "3" -> {
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void login() throws Exception {
        System.out.print("Username: ");
        String username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        AuthData authData = facade.login(username, password);
        state.setAuthData(authData);

        System.out.println("Successfully logged in!");
    }

    private void register() throws Exception {
        System.out.print("Username: ");
        String username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        System.out.print("Email: ");
        String email = scanner.nextLine();

        AuthData authData = facade.register(username, password, email);
        state.setAuthData(authData);

        System.out.println("Successfully registered!");
    }
}