import console.ConsoleApp;

import java.util.Scanner;

/**
 * Terminal entry point for the Smart Campus Lost & Found Management System.
 * Runs entirely in the console using Scanner, Java Collections, and local file storage.
 */
public class Main {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleApp app = new ConsoleApp(scanner);
            app.run();
        }
    }
}
