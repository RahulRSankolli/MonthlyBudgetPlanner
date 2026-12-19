package monthlybudgetplanner;

import java.io.*;
import java.time.LocalDate;
import java.util.*;

public class BudgetManager {
    private static final String DATA_FILE = "budget_data.csv";
    private List<Transaction> transactions;
    private double monthlyBudgetLimit = 25000.0;

    public BudgetManager() {
        this.transactions = new ArrayList<>();
        loadFromFile();
    }

    public void addTransaction(Transaction t) {
        transactions.add(t);
        saveToFile();
    }

    public void removeTransactionById(int id) {
        transactions.removeIf(t -> t.getId() == id);
        saveToFile();
    }

    public void clearAll() {
        transactions.clear();
        saveToFile();
    }

    public List<Transaction> getAllTransactions() {
        return new ArrayList<>(transactions);
    }

    public double getMonthlyBudgetLimit() {
        return monthlyBudgetLimit;
    }

    public void setMonthlyBudgetLimit(double monthlyBudgetLimit) {
        this.monthlyBudgetLimit = monthlyBudgetLimit;
    }

    public double getTotalIncome(String monthFilter, String typeFilter) {
        return getFilteredTransactions(monthFilter, "All").stream()
                .filter(t -> t.getType().equalsIgnoreCase("Income"))
                .mapToDouble(Transaction::getAmount)
                .sum();
    }

    public double getTotalExpense(String monthFilter, String typeFilter) {
        return getFilteredTransactions(monthFilter, "All").stream()
                .filter(t -> t.getType().equalsIgnoreCase("Expense"))
                .mapToDouble(Transaction::getAmount)
                .sum();
    }

    public List<Transaction> getFilteredTransactions(String monthFilter, String typeFilter) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            boolean matchesMonth = monthFilter == null || monthFilter.equals("All Months")
                    || t.getFormattedDate().startsWith(monthFilter);
            boolean matchesType = typeFilter == null || typeFilter.equals("All")
                    || t.getType().equalsIgnoreCase(typeFilter);
            if (matchesMonth && matchesType) {
                result.add(t);
            }
        }
        // FIX: reversed() applied once to the whole comparator so rows are newest-first
        result.sort(Comparator.comparing(Transaction::getDate).thenComparing(Transaction::getId).reversed());
        return result;
    }

    public Map<String, Double> getExpenseByCategory(String monthFilter) {
        Map<String, Double> map = new TreeMap<>();
        for (Transaction t : getFilteredTransactions(monthFilter, "Expense")) {
            map.put(t.getCategory(), map.getOrDefault(t.getCategory(), 0.0) + t.getAmount());
        }
        return map;
    }

    public Set<String> getAvailableMonths() {
        Set<String> months = new TreeSet<>(Collections.reverseOrder());
        months.add(LocalDate.now().toString().substring(0, 7));
        for (Transaction t : transactions) {
            months.add(t.getFormattedDate().substring(0, 7));
        }
        return months;
    }

    public void saveToFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(DATA_FILE))) {
            pw.println("ID,Type,Category,Description,Amount,Date");
            for (Transaction t : transactions) {
                pw.println(t.toCsvLine());
            }
        } catch (IOException e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }

    public void exportToFile(File file) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("ID,Type,Category,Description,Amount,Date");
            for (Transaction t : transactions) {
                pw.println(t.toCsvLine());
            }
        }
    }

    private void loadFromFile() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line = br.readLine(); // skip header
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    Transaction t = Transaction.fromCsvLine(line);
                    if (t != null) {
                        transactions.add(t);
                    }
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("Error loading data: " + e.getMessage());
        }
    }
}
