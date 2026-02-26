import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {

    static int validRecords = 0;
    static int searchResults = 0;
    static int booksAdded = 0;
    static int errors = 0;

    static List<Book> books = new ArrayList<>();
    static File catalog;

    public static void main(String[] args) {

        try {

            if (args.length < 2)
                throw new InsufficientArgumentsException("Not enough arguments");

            if (!args[0].endsWith(".txt"))
                throw new InvalidFileNameException("File must end with .txt");

            catalog = new File(args[0]);

            if (catalog.getParentFile() != null)
                catalog.getParentFile().mkdirs();

            if (!catalog.exists())
                catalog.createNewFile();

            // ========= Thread 1 =========
            Thread fileThread = new Thread(new FileReaderTask());
            fileThread.start();
            fileThread.join(); // Thread 1 finishes first

            // ========= Thread 2 =========
            Thread opThread = new Thread(new OperationAnalyzerTask(args[1]));
            opThread.start();
            opThread.join();

            // ========= Statistics =========
            System.out.println("\nStatistics:");
            System.out.println("Valid records: " + validRecords);
            System.out.println("Search results: " + searchResults);
            System.out.println("Books added: " + booksAdded);
            System.out.println("Errors: " + errors);

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            errors++;
        } finally {
            System.out.println("\nThank you for using the Library Book Tracker.");
        }
    }

    // ================= Thread 1 =================
    static class FileReaderTask implements Runnable {
        public void run() {
            System.out.println("[Thread 1]start");
            try (BufferedReader reader = new BufferedReader(new FileReader(catalog))) {

                String line;
                while ((line = reader.readLine()) != null) {

                    try {
                        Book book = Book.parse(line);
                        books.add(book);
                        validRecords++;
                    } catch (BookCatalogException e) {
                        logError(line, e, catalog);
                        errors++;
                    }
                }

            } catch (IOException e) {

                System.out.println("File error: " + e.getMessage());
                errors++;
            }
            System.out.println("[Thread 1] done");
        }
    }

    // ================= Thread 2 =================
    static class OperationAnalyzerTask implements Runnable {

        private final String operation;

        public OperationAnalyzerTask(String operation) {
            this.operation = operation;
        }

        public void run() {
            System.out.println("[Thread 2]start");
            try {

                if (operation.matches("\\d{13}")) {

                    List<Book> found = new ArrayList<>();

                    for (Book b : books)
                        if (b.getIsbn().equals(operation))
                            found.add(b);

                    if (found.size() > 1)
                        throw new DuplicateISBNException("Duplicate ISBN found");

                    printHeader();

                    if (found.size() == 1) {
                        printBook(found.get(0));
                        searchResults = 1;
                    }

                } else if (operation.matches("\\d+")) {
                    throw new InvalidISBNException("ISBN must be exactly 13 digits");

                } else if (operation.split(":").length == 4) {

                    Book newBook = Book.parse(operation);
                    booksAdded = 1;
                    int position = 0;
                    for (Book b : books) {
                        if (b.getTitle().compareToIgnoreCase(newBook.getTitle()) < 0)
                            position++;
                        else
                            break;
                    }

                    books.add(position, newBook);

                    try (BufferedWriter writer = new BufferedWriter(new FileWriter(catalog))) {
                        for (Book b : books) {
                            writer.write(b.toString());
                            writer.newLine();
                        }
                    }

                    printHeader();
                    printBook(newBook);

                } else {

                    printHeader();
                    for (Book b : books) {
                        if (b.getTitle().toLowerCase().contains(operation.toLowerCase())) {
                            printBook(b);
                            searchResults++;
                        }
                    }
                }

            } catch (Exception e) {
                logError(operation, e, catalog);
                System.out.println("Error: " + e.getMessage());
                errors++;
            }
            System.out.println("[Thread 2]done");
        }
    }

    static void printHeader() {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");
        System.out.println("---------------------------------------------------------------");
    }

    static void printBook(Book b) {
        System.out.printf("%-30s %-20s %-15s %5d%n", b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCopies());
    }

    static void logError(String text, Exception e, File catalog) {
        try {
            File logFile = (catalog != null && catalog.getParentFile() != null)
                    ? new File(catalog.getParentFile(), "errors.log")
                    : new File("errors.log");

            BufferedWriter log = new BufferedWriter(new FileWriter(logFile, true));

            String time = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"));

            log.write("[" + time + "] INVALID LINE: \"" + text + "\" - "
                    + e.getClass().getSimpleName() + ": " + e.getMessage());

            log.newLine();
            log.close();

        } catch (IOException ignored) {
        }
    }
}