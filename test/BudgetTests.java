package monthlybudgetplanner;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class BudgetTests {
    static int pass = 0, fail = 0;
    static void check(String id, String desc, String expected, String actual) {
        boolean ok = expected.equals(actual);
        if (ok) pass++; else fail++;
        System.out.printf("%s|%s|%s|%s|%s%n", id, desc, expected, actual, ok ? "PASS" : "FAIL");
    }
    public static void main(String[] a) throws Exception {
        Files.deleteIfExists(Paths.get("budget_data.csv"));
        BudgetManager m = new BudgetManager();
        check("TC01", "New manager starts empty", "0", String.valueOf(m.getAllTransactions().size()));
        m.addTransaction(new Transaction("Income", "Salary", "Monthly salary", 30000, LocalDate.parse("2026-12-01")));
        m.addTransaction(new Transaction("Expense", "Rent & Utilities", "Room rent", 8000, LocalDate.parse("2026-12-02")));
        m.addTransaction(new Transaction("Expense", "Food & Dining", "Groceries", 2500.50, LocalDate.parse("2026-12-05")));
        m.addTransaction(new Transaction("Expense", "Transport", "Metro card", 600, LocalDate.parse("2026-11-20")));
        m.addTransaction(new Transaction("Income", "Freelance", "Logo design", 4000, LocalDate.parse("2026-11-18")));
        check("TC02", "Add 5 transactions", "5", String.valueOf(m.getAllTransactions().size()));
        check("TC03", "Total income, All Months", "34000.00", String.format("%.2f", m.getTotalIncome("All Months", "All")));
        check("TC04", "Total expense, All Months", "11100.50", String.format("%.2f", m.getTotalExpense("All Months", "All")));
        check("TC05", "Total income, 2026-12", "30000.00", String.format("%.2f", m.getTotalIncome("2026-12", "All")));
        check("TC06", "Total expense, 2026-12", "10500.50", String.format("%.2f", m.getTotalExpense("2026-12", "All")));
        check("TC07", "Filter type=Expense, All Months", "3", String.valueOf(m.getFilteredTransactions("All Months", "Expense").size()));
        check("TC08", "Filter month=2026-11, type=All", "2", String.valueOf(m.getFilteredTransactions("2026-11", "All").size()));
        check("TC09", "Filter month=2026-12, type=Income", "1", String.valueOf(m.getFilteredTransactions("2026-12", "Income").size()));
        check("TC10", "Newest-first ordering (first row date)", "2026-12-05", m.getFilteredTransactions("All Months", "All").get(0).getFormattedDate());
        Map<String, Double> cat = m.getExpenseByCategory("2026-12");
        check("TC11", "Category breakdown 2026-12", "{Food & Dining=2500.5, Rent & Utilities=8000.0}", cat.toString());
        check("TC12", "Available months include data months", "true", String.valueOf(m.getAvailableMonths().containsAll(Arrays.asList("2026-12", "2026-11"))));
        int id = m.getAllTransactions().get(3).getId();
        m.removeTransactionById(id);
        check("TC13", "Delete one transaction by ID", "4", String.valueOf(m.getAllTransactions().size()));
        BudgetManager reloaded = new BudgetManager();
        check("TC14", "Auto-save then reload from budget_data.csv", "4", String.valueOf(reloaded.getAllTransactions().size()));
        m.addTransaction(new Transaction("Expense", "Other", "Tea, snacks, juice", 150, LocalDate.parse("2026-12-10")));
        BudgetManager r2 = new BudgetManager();
        boolean found = false;
        for (Transaction t : r2.getAllTransactions()) if (t.getDescription().equals("Tea; snacks; juice")) found = true;
        check("TC15", "Comma in description is escaped to ';' and reloads", "true", String.valueOf(found));
        check("TC16", "Malformed CSV line (3 fields) is rejected", "null", String.valueOf(Transaction.fromCsvLine("1,Income,Salary")));
        Transaction t1 = new Transaction("Income", "Salary", "x", 1, LocalDate.now());
        Transaction t2 = new Transaction("Income", "Salary", "y", 1, LocalDate.now());
        check("TC17", "Auto-generated IDs are unique and increasing", "true", String.valueOf(t2.getId() == t1.getId() + 1));
        File exp = new File("export_test.csv");
        m.exportToFile(exp);
        check("TC18", "CSV export writes header + rows", "6", String.valueOf(Files.readAllLines(exp.toPath()).size()));
        m.setMonthlyBudgetLimit(12000);
        double pct = Math.round(m.getTotalExpense("2026-12", "All") / m.getMonthlyBudgetLimit() * 100);
        check("TC19", "Budget used % (2026-12 vs 12000 limit)", "89.0", String.valueOf(pct));
        m.clearAll();
        check("TC20", "Clear all empties list", "0", String.valueOf(m.getAllTransactions().size()));
        check("TC21", "Clear all persisted (reload empty)", "0", String.valueOf(new BudgetManager().getAllTransactions().size()));
        System.out.println("SUMMARY|" + pass + " passed|" + fail + " failed");
    }
}
