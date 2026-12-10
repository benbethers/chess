package ui;

import java.io.InputStream;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class ConsoleInput implements AutoCloseable {

    private final Scanner scanner;
    private final BlockingQueue<InputEvent> inputEvents =
            new LinkedBlockingQueue<>();
    private final Thread inputReader;
    private volatile boolean closed;

    public ConsoleInput(InputStream inputStream) {
        scanner = new Scanner(inputStream);
        inputReader = new Thread(this::readInput, "console-input-reader");
        inputReader.setDaemon(true);
        inputReader.start();
    }

    public String readLine() {
        try {
            return getLine(inputEvents.take());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for input.", e);
        }
    }

    public String pollLine(long timeout, TimeUnit unit) {
        try {
            InputEvent event = inputEvents.poll(timeout, unit);
            return event == null ? null : getLine(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for input.", e);
        }
    }

    private void readInput() {
        try {
            while (!closed && scanner.hasNextLine()) {
                inputEvents.put(new InputEvent(scanner.nextLine(), false));
            }

            if (!closed) {
                inputEvents.put(new InputEvent(null, true));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IllegalStateException e) {
            if (!closed) {
                throw e;
            }
        }
    }

    private String getLine(InputEvent event) {
        if (event.endOfInput()) {
            throw new NoSuchElementException("Console input has ended.");
        }
        return event.line();
    }

    @Override
    public void close() {
        closed = true;
        scanner.close();
        inputReader.interrupt();
    }

    private record InputEvent(String line, boolean endOfInput) {
    }
}
