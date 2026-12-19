package monthlybudgetplanner;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

public class MainFrame extends JFrame {
    private BudgetManager manager;

    // Summary Labels
    private JLabel lblIncome;
    private JLabel lblExpense;
    private JLabel lblBalance;
    private JLabel lblBudgetLimit;
    private JProgressBar budgetProgress;

    // Input fields
    private JComboBox<String> cbType;
    private JComboBox<String> cbCategory;
    private JTextField txtDescription;
    private JTextField txtAmount;
    private JTextField txtDate;

    // Filters
    private JComboBox<String> cbFilterMonth;
    private JComboBox<String> cbFilterType;

    // Table & breakdown
    private DefaultTableModel tableModel;
    private JTable table;
    private JTextArea txtCategorySummary;

    private static final String[] INCOME_CATEGORIES = {"Salary", "Freelance", "Business", "Allowance", "Investment", "Other"};
    private static final String[] EXPENSE_CATEGORIES = {"Food & Dining", "Rent & Utilities", "Transport", "Shopping", "Education", "Health", "Entertainment", "Other"};

    public MainFrame() {
        manager = new BudgetManager();
        setTitle("Monthly Budget Planner");
        setSize(1020, 680);
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
        refreshAll();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(new Color(245, 247, 250));
        setContentPane(root);

        // Top Panel: Header + Summary Cards + Progress Bar
        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("Monthly Budget Planner");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        titleLabel.setForeground(new Color(30, 58, 138));
        topPanel.add(titleLabel, BorderLayout.WEST);

        JButton btnSetLimit = new JButton("Set Budget Limit");
        btnSetLimit.addActionListener(e -> onSetBudgetLimit());
        topPanel.add(btnSetLimit, BorderLayout.EAST);

        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 12, 0));
        cardsPanel.setOpaque(false);

        lblIncome = new JLabel("0.00");
        lblExpense = new JLabel("0.00");
        lblBalance = new JLabel("0.00");
        lblBudgetLimit = new JLabel("25000.00");

        cardsPanel.add(createCard("Total Income", lblIncome, new Color(22, 163, 74)));
        cardsPanel.add(createCard("Total Expenses", lblExpense, new Color(220, 38, 38)));
        cardsPanel.add(createCard("Net Balance", lblBalance, new Color(37, 99, 235)));
        cardsPanel.add(createCard("Budget Limit", lblBudgetLimit, new Color(107, 114, 128)));

        budgetProgress = new JProgressBar(0, 100);
        budgetProgress.setStringPainted(true);
        budgetProgress.setPreferredSize(new Dimension(100, 24));

        JPanel northWrapper = new JPanel(new BorderLayout(0, 10));
        northWrapper.setOpaque(false);
        northWrapper.add(topPanel, BorderLayout.NORTH);
        northWrapper.add(cardsPanel, BorderLayout.CENTER);
        northWrapper.add(budgetProgress, BorderLayout.SOUTH);

        root.add(northWrapper, BorderLayout.NORTH);

        // Left Panel: Add Transaction Form + Category Summary
        JPanel leftPanel = new JPanel(new BorderLayout(0, 12));
        leftPanel.setOpaque(false);
        leftPanel.setPreferredSize(new Dimension(280, 0));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(209, 213, 219), 1, true),
                new TitledBorder(new EmptyBorder(4, 4, 4, 4), "Add Transaction", TitledBorder.LEFT, TitledBorder.TOP,
                        new Font("SansSerif", Font.BOLD, 13), new Color(30, 58, 138))
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        cbType = new JComboBox<>(new String[]{"Expense", "Income"});
        cbCategory = new JComboBox<>(EXPENSE_CATEGORIES);
        txtDescription = new JTextField();
        txtAmount = new JTextField();
        txtDate = new JTextField(LocalDate.now().toString());

        cbType.addActionListener(e -> updateCategories());

        addFormRow(formPanel, gbc, 0, "Type:", cbType);
        addFormRow(formPanel, gbc, 1, "Category:", cbCategory);
        addFormRow(formPanel, gbc, 2, "Description:", txtDescription);
        addFormRow(formPanel, gbc, 3, "Amount:", txtAmount);
        addFormRow(formPanel, gbc, 4, "Date (YYYY-MM-DD):", txtDate);

        JButton btnAdd = new JButton("Add Transaction");
        btnAdd.setBackground(new Color(30, 58, 138));
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFocusPainted(false);
        btnAdd.addActionListener(e -> onAddTransaction());

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 6, 6, 6);
        formPanel.add(btnAdd, gbc);

        leftPanel.add(formPanel, BorderLayout.NORTH);

        txtCategorySummary = new JTextArea();
        txtCategorySummary.setEditable(false);
        txtCategorySummary.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txtCategorySummary.setBorder(new EmptyBorder(6, 6, 6, 6));
        JScrollPane summaryScroll = new JScrollPane(txtCategorySummary);
        summaryScroll.setBorder(new CompoundBorder(
                new LineBorder(new Color(209, 213, 219), 1, true),
                new TitledBorder(new EmptyBorder(2, 2, 2, 2), "Expenses by Category", TitledBorder.LEFT, TitledBorder.TOP,
                        new Font("SansSerif", Font.BOLD, 13), new Color(30, 58, 138))
        ));
        leftPanel.add(summaryScroll, BorderLayout.CENTER);

        root.add(leftPanel, BorderLayout.WEST);

        // Center Panel: Filters + Table + Action Buttons
        JPanel centerPanel = new JPanel(new BorderLayout(0, 8));
        centerPanel.setOpaque(false);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterPanel.setBackground(Color.WHITE);
        filterPanel.setBorder(new LineBorder(new Color(209, 213, 219), 1, true));

        cbFilterMonth = new JComboBox<>(new String[]{"All Months"});
        cbFilterType = new JComboBox<>(new String[]{"All", "Income", "Expense"});
        cbFilterMonth.addActionListener(e -> refreshTableAndSummary());
        cbFilterType.addActionListener(e -> refreshTableAndSummary());

        filterPanel.add(new JLabel("Month:"));
        filterPanel.add(cbFilterMonth);
        filterPanel.add(new JLabel("Type:"));
        filterPanel.add(cbFilterType);

        centerPanel.add(filterPanel, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new String[]{"ID", "Date", "Type", "Category", "Description", "Amount"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(90);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(200);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(new LineBorder(new Color(209, 213, 219), 1, true));
        centerPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel bottomActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        bottomActions.setOpaque(false);

        JButton btnDelete = new JButton("Delete Selected");
        btnDelete.addActionListener(e -> onDeleteSelected());

        JButton btnExport = new JButton("Export CSV");
        btnExport.addActionListener(e -> onExportCsv());

        JButton btnClear = new JButton("Clear All");
        btnClear.addActionListener(e -> onClearAll());

        bottomActions.add(btnExport);
        bottomActions.add(btnDelete);
        bottomActions.add(btnClear);

        centerPanel.add(bottomActions, BorderLayout.SOUTH);
        root.add(centerPanel, BorderLayout.CENTER);
    }

    private JPanel createCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
                new MatteBorder(0, 4, 0, 0, accent),
                new CompoundBorder(
                        new LineBorder(new Color(229, 231, 235), 1),
                        new EmptyBorder(10, 12, 10, 12)
                )
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTitle.setForeground(new Color(75, 85, 99));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        valueLabel.setForeground(accent);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(field, gbc);
    }

    private void updateCategories() {
        cbCategory.removeAllItems();
        String[] list = "Income".equals(cbType.getSelectedItem()) ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        for (String item : list) {
            cbCategory.addItem(item);
        }
    }

    private void onAddTransaction() {
        String type = (String) cbType.getSelectedItem();
        String category = (String) cbCategory.getSelectedItem();
        String desc = txtDescription.getText().trim();
        String amtStr = txtAmount.getText().trim();
        String dateStr = txtDate.getText().trim();

        if (desc.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a description.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amtStr);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive amount.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dateStr);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Please enter date in YYYY-MM-DD format.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        manager.addTransaction(new Transaction(type, category, desc, amount, date));
        txtDescription.setText("");
        txtAmount.setText("");
        refreshAll();
    }

    private void onDeleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a transaction to delete.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int id = Integer.parseInt(tableModel.getValueAt(row, 0).toString());
        manager.removeTransactionById(id);
        refreshAll();
    }

    private void onClearAll() {
        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete all transactions?", "Confirm Clear", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            manager.clearAll();
            refreshAll();
        }
    }

    private void onSetBudgetLimit() {
        String input = JOptionPane.showInputDialog(this, "Enter monthly budget limit:", manager.getMonthlyBudgetLimit());
        if (input != null && !input.trim().isEmpty()) {
            try {
                double limit = Double.parseDouble(input.trim());
                if (limit <= 0) throw new NumberFormatException();
                manager.setMonthlyBudgetLimit(limit);
                refreshTableAndSummary();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Please enter a valid positive number.", "Invalid Limit", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onExportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("monthly_budget_export.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                manager.exportToFile(chooser.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Exported successfully!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshAll() {
        String selectedMonth = (String) cbFilterMonth.getSelectedItem();
        cbFilterMonth.removeAllItems();
        cbFilterMonth.addItem("All Months");
        for (String m : manager.getAvailableMonths()) {
            cbFilterMonth.addItem(m);
        }
        if (selectedMonth != null) {
            cbFilterMonth.setSelectedItem(selectedMonth);
        }
        refreshTableAndSummary();
    }

    private void refreshTableAndSummary() {
        String month = (String) cbFilterMonth.getSelectedItem();
        String type = (String) cbFilterType.getSelectedItem();

        tableModel.setRowCount(0);
        for (Transaction t : manager.getFilteredTransactions(month, type)) {
            tableModel.addRow(new Object[]{
                    t.getId(),
                    t.getFormattedDate(),
                    t.getType(),
                    t.getCategory(),
                    t.getDescription(),
                    String.format("%.2f", t.getAmount())
            });
        }

        double income = manager.getTotalIncome(month, type);
        double expense = manager.getTotalExpense(month, type);
        double balance = income - expense;
        double limit = manager.getMonthlyBudgetLimit();

        lblIncome.setText(String.format("%.2f", income));
        lblExpense.setText(String.format("%.2f", expense));
        lblBalance.setText(String.format("%.2f", balance));
        lblBudgetLimit.setText(String.format("%.2f", limit));

        int pct = limit > 0 ? (int) Math.min(100, Math.round((expense / limit) * 100)) : 0;
        budgetProgress.setValue(pct);
        budgetProgress.setString(String.format("Budget Used: %d%% (%.2f / %.2f)", pct, expense, limit));
        if (pct >= 90) {
            budgetProgress.setForeground(new Color(220, 38, 38));
        } else if (pct >= 70) {
            budgetProgress.setForeground(new Color(217, 119, 6));
        } else {
            budgetProgress.setForeground(new Color(22, 163, 74));
        }

        StringBuilder sb = new StringBuilder();
        Map<String, Double> byCat = manager.getExpenseByCategory(month);
        if (byCat.isEmpty()) {
            sb.append("No expenses recorded.");
        } else {
            for (Map.Entry<String, Double> entry : byCat.entrySet()) {
                sb.append(String.format("%-18s %8.2f%n", entry.getKey(), entry.getValue()));
            }
        }
        txtCategorySummary.setText(sb.toString());
    }
}
