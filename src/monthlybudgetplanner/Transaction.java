package monthlybudgetplanner;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Transaction {
    private static int nextId = 1;
    private int id;
    private String type; // "Income" or "Expense"
    private String category;
    private String description;
    private double amount;
    private LocalDate date;

    public Transaction(String type, String category, String description, double amount, LocalDate date) {
        this.id = nextId++;
        this.type = type;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.date = date;
    }

    public Transaction(int id, String type, String category, String description, double amount, LocalDate date) {
        this.id = id;
        if (id >= nextId) {
            nextId = id + 1;
        }
        this.type = type;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.date = date;
    }

    public int getId() { return id; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public double getAmount() { return amount; }
    public LocalDate getDate() { return date; }

    public String getFormattedDate() {
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public String toCsvLine() {
        String safeDesc = description.replace(",", ";");
        return id + "," + type + "," + category + "," + safeDesc + "," + amount + "," + getFormattedDate();
    }

    public static Transaction fromCsvLine(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < 6) {
            return null;
        }
        int id = Integer.parseInt(parts[0].trim());
        String type = parts[1].trim();
        String category = parts[2].trim();
        String desc = parts[3].trim();
        double amount = Double.parseDouble(parts[4].trim());
        LocalDate date = LocalDate.parse(parts[5].trim(), DateTimeFormatter.ISO_LOCAL_DATE);
        return new Transaction(id, type, category, desc, amount, date);
    }
}
