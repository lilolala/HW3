public class Book {
    private String title;
    private String author;
    private String isbn;
    private int copies;

    public Book(String title, String author, String isbn, int copies) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.copies = copies;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getIsbn() {
        return isbn;
    }

    public int getCopies() {
        return copies;
    }

    public static Book parse(String line) throws BookCatalogException {

        String[] parts = line.split(":");

        if (parts.length != 4)
            throw new MalformedBookEntryException("Invalid format");

        String title = parts[0].trim();
        String author = parts[1].trim();
        String isbn = parts[2].trim();
        String copiesText = parts[3].trim();

        if (parts[0].isEmpty())
            throw new MalformedBookEntryException("Title is empty");

        if (parts[1].isEmpty())
            throw new MalformedBookEntryException("Author is empty");

        if (!isbn.matches("\\d{13}"))
            throw new InvalidISBNException("ISBN must be 13 digits");

        int copies;

        try {
            copies = Integer.parseInt(copiesText);
        } catch (NumberFormatException ex) {
            throw new MalformedBookEntryException("Copies must be a number");
        }

        if (copies <= 0)
            throw new MalformedBookEntryException("Copies must be positive");

        return new Book(title, author, isbn, copies);
    }

    @Override
    public String toString() {
        return title + ":" + author + ":" + isbn + ":" + copies;
    }
}