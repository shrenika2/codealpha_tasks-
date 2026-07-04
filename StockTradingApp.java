import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class StockTradingApp extends JFrame {

    // Theme Color Palette (Catppuccin Mocha inspired)
    private static final Color COLOR_BG = new Color(0x1E, 0x1E, 0x2E);          // Base dark
    private static final Color COLOR_CARD_BG = new Color(0x25, 0x25, 0x38);     // Card containers
    private static final Color COLOR_INPUT_BG = new Color(0x11, 0x11, 0x1B);    // Dark inputs
    private static final Color COLOR_TEXT_PRIMARY = new Color(0xCD, 0xD6, 0xF4);  // White text
    private static final Color COLOR_TEXT_MUTED = new Color(0xA6, 0xAD, 0xC8);   // Muted text
    private static final Color COLOR_ACCENT_BLUE = new Color(0x89, 0xB4, 0xFA);  // Cash blue
    private static final Color COLOR_ACCENT_GREEN = new Color(0xA6, 0xE3, 0xA1); // Profit green
    private static final Color COLOR_ACCENT_RED = new Color(0xF3, 0x8B, 0xA8);    // Loss red
    private static final Color COLOR_ACCENT_YELLOW = new Color(0xF9, 0xE2, 0xAF); // Invested yellow
    private static final Color COLOR_ACCENT_PURPLE = new Color(0xCBA6F7);       // Net worth purple

    // Typography
    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_VALUE = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private static final String PORTFOLIO_FILE = "portfolio_data.txt";
    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("$#,##0.00");
    private static final DecimalFormat PERCENT_FORMAT = new DecimalFormat("+0.00%;-0.00%");

    // Market Database
    private final List<Stock> marketStocks = new ArrayList<>();
    private final Map<String, Stock> stockLookup = new HashMap<>();

    // Portfolio state
    private double cashBalance = 10000.00;
    private final Map<String, Holding> holdings = new HashMap<>();
    private final List<Transaction> transactionHistory = new ArrayList<>();

    // UI elements
    private JTable tableMarket;
    private DefaultTableModel modelMarket;
    private JTable tableHoldings;
    private DefaultTableModel modelHoldings;
    private JTable tableHistory;
    private DefaultTableModel modelHistory;

    // Stat Cards
    private StatCard cardNetWorth;
    private StatCard cardCash;
    private StatCard cardStockValue;
    private StatCard cardPL;

    // Order Panel elements
    private ModernTextField txtOrderSymbol;
    private JComboBox<String> comboOrderType;
    private ModernTextField txtOrderQty;
    private JLabel lblEstimatedTotal;

    public StockTradingApp() {
        super("Apex Stock Trading Simulator");
        initializeMarket();
        initComponents();
        setupLayout();
        loadPortfolio();
        updateDashboard();
        startMarketSimulation();
    }

    private void initializeMarket() {
        marketStocks.add(new Stock("AAPL", "Apple Inc.", 185.50));
        marketStocks.add(new Stock("MSFT", "Microsoft Corp.", 415.20));
        marketStocks.add(new Stock("GOOGL", "Alphabet Inc.", 172.80));
        marketStocks.add(new Stock("AMZN", "Amazon.com Inc.", 180.10));
        marketStocks.add(new Stock("TSLA", "Tesla Inc.", 175.40));
        marketStocks.add(new Stock("NVDA", "NVIDIA Corp.", 875.00));
        marketStocks.add(new Stock("NFLX", "Netflix Inc.", 610.30));
        marketStocks.add(new Stock("META", "Meta Platforms", 475.60));

        for (Stock s : marketStocks) {
            stockLookup.put(s.getSymbol(), s);
        }
    }

    private void initComponents() {
        // 1. Market Table Setup
        String[] marketCols = {"Symbol", "Name", "Price", "Change %"};
        modelMarket = new DefaultTableModel(marketCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        tableMarket = new JTable(modelMarket);
        styleTable(tableMarket);
        tableMarket.getColumnModel().getColumn(3).setCellRenderer(new PriceChangeRenderer());

        // Fill initial market data
        refreshMarketTable();

        // Clicking a stock on market board copies symbol to order form
        tableMarket.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableMarket.getSelectedRow();
                if (row != -1) {
                    String symbol = (String) modelMarket.getValueAt(row, 0);
                    txtOrderSymbol.setText(symbol);
                    calculateEstimatedTotal();
                }
            }
        });

        // 2. Holdings Table Setup
        String[] holdingsCols = {"Symbol", "Shares Owned", "Avg Buy Price", "Current Price", "Value", "Total P&L"};
        modelHoldings = new DefaultTableModel(holdingsCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        tableHoldings = new JTable(modelHoldings);
        styleTable(tableHoldings);
        tableHoldings.getColumnModel().getColumn(5).setCellRenderer(new ProfitLossCellRenderer());

        // 3. History Table Setup
        String[] historyCols = {"Date/Time", "Type", "Symbol", "Quantity", "Price", "Total"};
        modelHistory = new DefaultTableModel(historyCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        tableHistory = new JTable(modelHistory);
        styleTable(tableHistory);

        // 4. Cards Setup
        cardNetWorth = new StatCard("PORTFOLIO NET WORTH", "$10,000.00", "Total assets value", COLOR_ACCENT_PURPLE);
        cardCash = new StatCard("AVAILABLE CASH", "$10,000.00", "Liquid buying power", COLOR_ACCENT_BLUE);
        cardStockValue = new StatCard("INVESTED VALUE", "$0.00", "Stock assets value", COLOR_ACCENT_YELLOW);
        cardPL = new StatCard("ALL-TIME RETURN", "$0.00 (0.00%)", "Total gains/losses", COLOR_ACCENT_GREEN);

        // 5. Order inputs
        txtOrderSymbol = new ModernTextField("Stock Symbol");
        comboOrderType = new JComboBox<>(new String[]{"BUY", "SELL"});
        comboOrderType.setBackground(COLOR_INPUT_BG);
        comboOrderType.setForeground(COLOR_TEXT_PRIMARY);
        comboOrderType.setFont(FONT_BODY);
        comboOrderType.setBorder(BorderFactory.createLineBorder(new Color(0x31, 0x32, 0x44)));

        txtOrderQty = new ModernTextField("Quantity");
        lblEstimatedTotal = new JLabel("Estimated Total: $0.00");
        lblEstimatedTotal.setFont(FONT_BODY_BOLD);
        lblEstimatedTotal.setForeground(COLOR_TEXT_MUTED);

        // Dynamic pricing updates on order quantity edits
        DocumentListener orderCalcListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { calculateEstimatedTotal(); }
            @Override
            public void removeUpdate(DocumentEvent e) { calculateEstimatedTotal(); }
            @Override
            public void changedUpdate(DocumentEvent e) { calculateEstimatedTotal(); }
        };
        txtOrderSymbol.getDocument().addDocumentListener(orderCalcListener);
        txtOrderQty.getDocument().addDocumentListener(orderCalcListener);
        comboOrderType.addActionListener(e -> calculateEstimatedTotal());
    }

    private void styleTable(JTable table) {
        table.setBackground(COLOR_CARD_BG);
        table.setForeground(COLOR_TEXT_PRIMARY);
        table.setGridColor(new Color(0x31, 0x32, 0x44));
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setSelectionBackground(new Color(0x45, 0x47, 0x5A));
        table.setSelectionForeground(COLOR_TEXT_PRIMARY);
        table.setShowVerticalLines(false);
        table.setFocusable(false);

        // Standard paddings
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int r, int c) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, r, c);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    setBackground(r % 2 == 0 ? COLOR_CARD_BG : new Color(0x2B, 0x2B, 0x40));
                }
                return this;
            }
        });

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(0x11, 0x11, 0x1B));
        header.setForeground(COLOR_TEXT_PRIMARY);
        header.setFont(FONT_BODY_BOLD);
        header.setPreferredSize(new Dimension(header.getWidth(), 38));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);
    }

    private void setupLayout() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        JPanel mainPane = new JPanel(new BorderLayout(15, 15));
        mainPane.setBackground(COLOR_BG);
        mainPane.setBorder(new EmptyBorder(15, 20, 15, 20));
        setContentPane(mainPane);

        // Header Title
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        JLabel lblTitle = new JLabel("APEX TRADING SIMULATOR");
        lblTitle.setFont(FONT_HEADER);
        lblTitle.setForeground(COLOR_TEXT_PRIMARY);
        headerPanel.add(lblTitle, BorderLayout.WEST);

        JLabel lblSub = new JLabel("Live Markets Running | simulated cash environment");
        lblSub.setFont(FONT_SUBTITLE);
        lblSub.setForeground(COLOR_ACCENT_GREEN);
        headerPanel.add(lblSub, BorderLayout.EAST);
        mainPane.add(headerPanel, BorderLayout.NORTH);

        // Stat Card Grid (Top)
        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 15, 0));
        statsGrid.setOpaque(false);
        statsGrid.setPreferredSize(new Dimension(0, 110));
        statsGrid.add(cardNetWorth);
        statsGrid.add(cardCash);
        statsGrid.add(cardStockValue);
        statsGrid.add(cardPL);
        mainPane.add(statsGrid, BorderLayout.CENTER);

        // Bottom Dashboard Split (Left Markets Panel, Right Portfolio Panels)
        JPanel bodySplit = new JPanel(new BorderLayout(15, 15));
        bodySplit.setOpaque(false);
        bodySplit.setPreferredSize(new Dimension(0, 430));

        // Market Panel (Left)
        RoundedPanel marketPanel = new RoundedPanel(16, COLOR_CARD_BG);
        marketPanel.setLayout(new BorderLayout());
        marketPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        marketPanel.setPreferredSize(new Dimension(380, 0));

        JLabel lblMarketTitle = new JLabel("STOCK MARKET BOARD");
        lblMarketTitle.setFont(FONT_TITLE);
        lblMarketTitle.setForeground(COLOR_TEXT_PRIMARY);
        lblMarketTitle.setBorder(new EmptyBorder(0, 0, 8, 0));
        marketPanel.add(lblMarketTitle, BorderLayout.NORTH);

        JScrollPane scrollMarket = new JScrollPane(tableMarket);
        scrollMarket.setBorder(BorderFactory.createEmptyBorder());
        scrollMarket.setOpaque(false);
        scrollMarket.getViewport().setOpaque(false);
        scrollMarket.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        marketPanel.add(scrollMarket, BorderLayout.CENTER);

        bodySplit.add(marketPanel, BorderLayout.WEST);

        // Tabbed Panel (Right)
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(FONT_TITLE);
        tabbedPane.setBackground(COLOR_CARD_BG);
        tabbedPane.setForeground(COLOR_TEXT_MUTED);

        // Holdings Tab Panel
        JPanel panelHoldingsTab = new JPanel(new BorderLayout());
        panelHoldingsTab.setBackground(COLOR_CARD_BG);
        panelHoldingsTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollHoldings = new JScrollPane(tableHoldings);
        scrollHoldings.setBorder(BorderFactory.createEmptyBorder());
        scrollHoldings.setOpaque(false);
        scrollHoldings.getViewport().setOpaque(false);
        panelHoldingsTab.add(scrollHoldings, BorderLayout.CENTER);

        tabbedPane.addTab("My Holdings", panelHoldingsTab);

        // Trade Action Tab Panel
        JPanel panelTradeTab = new JPanel(new GridBagLayout());
        panelTradeTab.setBackground(COLOR_CARD_BG);
        panelTradeTab.setBorder(new EmptyBorder(25, 40, 25, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 0, 10, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblSymbolTitle = new JLabel("STOCK TICKER SYMBOL");
        lblSymbolTitle.setFont(FONT_SUBTITLE);
        lblSymbolTitle.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 0;
        panelTradeTab.add(lblSymbolTitle, gbc);

        gbc.gridy = 1;
        panelTradeTab.add(txtOrderSymbol, gbc);

        JLabel lblTypeTitle = new JLabel("TRANSACTION ACTION");
        lblTypeTitle.setFont(FONT_SUBTITLE);
        lblTypeTitle.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 2;
        panelTradeTab.add(lblTypeTitle, gbc);

        gbc.gridy = 3;
        panelTradeTab.add(comboOrderType, gbc);

        JLabel lblQtyTitle = new JLabel("QUANTITY (SHARES)");
        lblQtyTitle.setFont(FONT_SUBTITLE);
        lblQtyTitle.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 4;
        panelTradeTab.add(lblQtyTitle, gbc);

        gbc.gridy = 5;
        panelTradeTab.add(txtOrderQty, gbc);

        gbc.gridy = 6;
        panelTradeTab.add(lblEstimatedTotal, gbc);

        ModernButton btnExecute = new ModernButton("Submit Order", COLOR_ACCENT_BLUE);
        btnExecute.addActionListener(e -> executeOrderAction());
        gbc.gridy = 7;
        gbc.insets = new Insets(20, 0, 10, 0);
        panelTradeTab.add(btnExecute, gbc);

        tabbedPane.addTab("Place Order", panelTradeTab);

        // History Tab Panel
        JPanel panelHistoryTab = new JPanel(new BorderLayout());
        panelHistoryTab.setBackground(COLOR_CARD_BG);
        panelHistoryTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollHistory = new JScrollPane(tableHistory);
        scrollHistory.setBorder(BorderFactory.createEmptyBorder());
        scrollHistory.setOpaque(false);
        scrollHistory.getViewport().setOpaque(false);
        panelHistoryTab.add(scrollHistory, BorderLayout.CENTER);

        tabbedPane.addTab("Transaction Logs", panelHistoryTab);

        bodySplit.add(tabbedPane, BorderLayout.CENTER);
        mainPane.add(bodySplit, BorderLayout.SOUTH);
    }

    private void calculateEstimatedTotal() {
        String sym = txtOrderSymbol.getText().trim().toUpperCase();
        String qtyStr = txtOrderQty.getText().trim();

        if (sym.isEmpty() || !stockLookup.containsKey(sym) || qtyStr.isEmpty()) {
            lblEstimatedTotal.setText("Estimated Total: $0.00");
            lblEstimatedTotal.setForeground(COLOR_TEXT_MUTED);
            return;
        }

        try {
            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) {
                lblEstimatedTotal.setText("Quantity must be positive");
                lblEstimatedTotal.setForeground(COLOR_ACCENT_RED);
                return;
            }

            Stock s = stockLookup.get(sym);
            double total = s.getPrice() * qty;
            lblEstimatedTotal.setText("Estimated Total: " + CURRENCY_FORMAT.format(total));
            
            // Highlight color depending on affordability
            if (comboOrderType.getSelectedItem().equals("BUY")) {
                if (total > cashBalance) {
                    lblEstimatedTotal.setForeground(COLOR_ACCENT_RED); // Can't afford
                } else {
                    lblEstimatedTotal.setForeground(COLOR_ACCENT_GREEN); // Affordable
                }
            } else {
                Holding h = holdings.get(sym);
                if (h == null || h.getShares() < qty) {
                    lblEstimatedTotal.setForeground(COLOR_ACCENT_RED); // Don't own enough
                } else {
                    lblEstimatedTotal.setForeground(COLOR_ACCENT_GREEN); // Owns enough
                }
            }

        } catch (NumberFormatException e) {
            lblEstimatedTotal.setText("Invalid quantity numeric value");
            lblEstimatedTotal.setForeground(COLOR_ACCENT_RED);
        }
    }

    private void executeOrderAction() {
        String sym = txtOrderSymbol.getText().trim().toUpperCase();
        String action = (String) comboOrderType.getSelectedItem();
        String qtyStr = txtOrderQty.getText().trim();

        if (sym.isEmpty() || !stockLookup.containsKey(sym)) {
            showError("Please enter or select a valid stock symbol.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(qtyStr);
            if (qty <= 0) {
                showError("Order quantity must be positive.");
                return;
            }
        } catch (NumberFormatException e) {
            showError("Please enter a valid numeric quantity.");
            return;
        }

        Stock stock = stockLookup.get(sym);
        double sharePrice = stock.getPrice();
        double orderTotal = sharePrice * qty;

        if ("BUY".equals(action)) {
            if (orderTotal > cashBalance) {
                showError("Insufficient cash balance.\nTotal cost: " + CURRENCY_FORMAT.format(orderTotal) + "\nAvailable cash: " + CURRENCY_FORMAT.format(cashBalance));
                return;
            }
            cashBalance -= orderTotal;
            
            Holding holding = holdings.getOrDefault(sym, new Holding(sym, 0, 0.0));
            int oldShares = holding.getShares();
            double oldAvg = holding.getAvgBuyPrice();
            
            int newShares = oldShares + qty;
            double newAvg = ((oldShares * oldAvg) + orderTotal) / newShares;
            
            holding.setShares(newShares);
            holding.setAvgBuyPrice(newAvg);
            holdings.put(sym, holding);

            logTransaction(action, sym, qty, sharePrice);

        } else { // SELL
            Holding holding = holdings.get(sym);
            if (holding == null || holding.getShares() < qty) {
                showError("Insufficient portfolio shares.\nYou only own " + (holding == null ? 0 : holding.getShares()) + " shares of " + sym);
                return;
            }

            cashBalance += orderTotal;
            holding.setShares(holding.getShares() - qty);
            
            if (holding.getShares() == 0) {
                holdings.remove(sym);
            } else {
                holdings.put(sym, holding);
            }

            logTransaction(action, sym, qty, sharePrice);
        }

        txtOrderQty.reset();
        calculateEstimatedTotal();
        updateDashboard();
        savePortfolio();
    }

    private void logTransaction(String type, String symbol, int qty, double price) {
        Transaction tx = new Transaction(new Date(), type, symbol, qty, price);
        transactionHistory.add(tx);
        
        // Add to historical JTable view (newest first)
        modelHistory.insertRow(0, new Object[]{
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(tx.getDate()),
                tx.getType(),
                tx.getSymbol(),
                tx.getQuantity(),
                CURRENCY_FORMAT.format(tx.getPrice()),
                CURRENCY_FORMAT.format(tx.getTotalCost())
        });
    }

    private void refreshMarketTable() {
        modelMarket.setRowCount(0);
        for (Stock s : marketStocks) {
            modelMarket.addRow(new Object[]{
                    s.getSymbol(),
                    s.getName(),
                    CURRENCY_FORMAT.format(s.getPrice()),
                    PERCENT_FORMAT.format(s.getChangePercent())
            });
        }
    }

    private void updateDashboard() {
        double stockValue = 0.0;
        double netInvestment = 0.0;

        modelHoldings.setRowCount(0);
        for (Holding h : holdings.values()) {
            Stock currentStock = stockLookup.get(h.getSymbol());
            double currentPrice = currentStock.getPrice();
            double totalVal = h.getShares() * currentPrice;
            double totalCost = h.getShares() * h.getAvgBuyPrice();
            double pl = totalVal - totalCost;

            stockValue += totalVal;
            netInvestment += totalCost;

            modelHoldings.addRow(new Object[]{
                    h.getSymbol(),
                    h.getShares(),
                    CURRENCY_FORMAT.format(h.getAvgBuyPrice()),
                    CURRENCY_FORMAT.format(currentPrice),
                    CURRENCY_FORMAT.format(totalVal),
                    CURRENCY_FORMAT.format(pl)
            });
        }

        double netWorth = cashBalance + stockValue;
        double totalPL = netWorth - 10000.00; // Assuming starting capital of $10,000.00
        double plPercentage = totalPL / 10000.00;

        cardNetWorth.setValue(CURRENCY_FORMAT.format(netWorth));
        cardCash.setValue(CURRENCY_FORMAT.format(cashBalance));
        cardStockValue.setValue(CURRENCY_FORMAT.format(stockValue));
        
        cardPL.setValue(CURRENCY_FORMAT.format(totalPL) + " (" + PERCENT_FORMAT.format(plPercentage) + ")");
        if (totalPL >= 0) {
            cardPL.setValueColor(COLOR_ACCENT_GREEN);
        } else {
            cardPL.setValueColor(COLOR_ACCENT_RED);
        }
    }

    private void startMarketSimulation() {
        // Runs every 3 seconds to update stock prices
        javax.swing.Timer timer = new javax.swing.Timer(3000, e -> {
            Random r = new Random();
            for (Stock s : marketStocks) {
                double prevPrice = s.getPrice();
                // Fluctuate price by a random walk (-2.5% to +2.5%)
                double percentChange = (r.nextDouble() * 0.05) - 0.025;
                double newPrice = prevPrice * (1.0 + percentChange);
                
                // Keep stock price bounded above $1.00
                s.setPrice(Math.max(1.0, newPrice));
            }

            refreshMarketTable();
            updateDashboard();
            calculateEstimatedTotal();
        });
        timer.start();
    }

    private void savePortfolio() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(PORTFOLIO_FILE))) {
            writer.println(cashBalance);
            writer.println("HOLDINGS");
            for (Holding h : holdings.values()) {
                writer.println(h.getSymbol() + "," + h.getShares() + "," + h.getAvgBuyPrice());
            }
            writer.println("TRANSACTIONS");
            for (Transaction tx : transactionHistory) {
                writer.println(tx.getDate().getTime() + "," + tx.getType() + "," + tx.getSymbol() + "," + tx.getQuantity() + "," + tx.getPrice());
            }
        } catch (IOException e) {
            System.err.println("Failed to save portfolio: " + e.getMessage());
        }
    }

    private void loadPortfolio() {
        File file = new File(PORTFOLIO_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line != null) {
                cashBalance = Double.parseDouble(line);
            }

            String section = "";
            while ((line = reader.readLine()) != null) {
                if (line.equals("HOLDINGS") || line.equals("TRANSACTIONS")) {
                    section = line;
                    continue;
                }

                String[] parts = line.split(",");
                if ("HOLDINGS".equals(section) && parts.length == 3) {
                    String sym = parts[0];
                    int qty = Integer.parseInt(parts[1]);
                    double avgPrice = Double.parseDouble(parts[2]);
                    holdings.put(sym, new Holding(sym, qty, avgPrice));
                } else if ("TRANSACTIONS".equals(section) && parts.length == 5) {
                    long time = Long.parseLong(parts[0]);
                    String type = parts[1];
                    String sym = parts[2];
                    int qty = Integer.parseInt(parts[3]);
                    double price = Double.parseDouble(parts[4]);
                    
                    Transaction tx = new Transaction(new Date(time), type, sym, qty, price);
                    transactionHistory.add(tx);
                    
                    // Populate history model
                    modelHistory.addRow(new Object[]{
                            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(tx.getDate()),
                            tx.getType(),
                            tx.getSymbol(),
                            tx.getQuantity(),
                            CURRENCY_FORMAT.format(tx.getPrice()),
                            CURRENCY_FORMAT.format(tx.getTotalCost())
                    });
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load portfolio data, resetting config: " + e.getMessage());
            cashBalance = 10000.00;
            holdings.clear();
            transactionHistory.clear();
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Order Refused / Error", JOptionPane.ERROR_MESSAGE);
    }

    // =====================================
    // INNER MODELS & DATA STRUCTURES
    // =====================================

    // Stock Data Model
    public static class Stock {
        private final String symbol;
        private final String name;
        private double price;
        private double initialPrice;

        public Stock(String symbol, String name, double initialPrice) {
            this.symbol = symbol;
            this.name = name;
            this.initialPrice = initialPrice;
            this.price = initialPrice;
        }

        public String getSymbol() { return symbol; }
        public String getName() { return name; }
        public double getPrice() { return price; }
        
        public void setPrice(double price) {
            this.price = price;
        }

        public double getChangePercent() {
            return (price - initialPrice) / initialPrice;
        }
    }

    // Holdings Data Model
    public static class Holding {
        private final String symbol;
        private int shares;
        private double avgBuyPrice;

        public Holding(String symbol, int shares, double avgBuyPrice) {
            this.symbol = symbol;
            this.shares = shares;
            this.avgBuyPrice = avgBuyPrice;
        }

        public String getSymbol() { return symbol; }
        public int getShares() { return shares; }
        public void setShares(int shares) { this.shares = shares; }
        public double getAvgBuyPrice() { return avgBuyPrice; }
        public void setAvgBuyPrice(double avg) { this.avgBuyPrice = avg; }
    }

    // Transaction Logger Model
    public static class Transaction {
        private final Date date;
        private final String type;
        private final String symbol;
        private final int quantity;
        private final double price;

        public Transaction(Date date, String type, String symbol, int quantity, double price) {
            this.date = date;
            this.type = type;
            this.symbol = symbol;
            this.quantity = quantity;
            this.price = price;
        }

        public Date getDate() { return date; }
        public String getType() { return type; }
        public String getSymbol() { return symbol; }
        public int getQuantity() { return quantity; }
        public double getPrice() { return price; }
        public double getTotalCost() { return price * quantity; }
    }

    // Custom Rounded Panel Container
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color backgroundColor;

        public RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.backgroundColor = bg;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
        }
    }

    // Custom Stat Card GUI Widget
    public static class StatCard extends RoundedPanel {
        private final JLabel lblTitle;
        private final JLabel lblValue;
        private final JLabel lblSubtext;
        private final Color themeColor;

        public StatCard(String title, String value, String subtext, Color themeColor) {
            super(16, COLOR_CARD_BG);
            this.themeColor = themeColor;
            setLayout(new GridLayout(3, 1, 0, 2));
            setBorder(new EmptyBorder(12, 16, 12, 16));

            lblTitle = new JLabel(title);
            lblTitle.setFont(FONT_TITLE);
            lblTitle.setForeground(COLOR_TEXT_MUTED);
            add(lblTitle);

            lblValue = new JLabel(value);
            lblValue.setFont(FONT_VALUE);
            lblValue.setForeground(themeColor);
            add(lblValue);

            lblSubtext = new JLabel(subtext);
            lblSubtext.setFont(FONT_SUBTITLE);
            lblSubtext.setForeground(COLOR_TEXT_MUTED);
            add(lblSubtext);
        }

        public void setValue(String val) {
            lblValue.setText(val);
        }

        public void setValueColor(Color c) {
            lblValue.setForeground(c);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            // Draw visual accent bar on the left edge
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(themeColor);
            g2.fill(new RoundRectangle2D.Double(4, 15, 4, getHeight() - 30, 2, 2));
            g2.dispose();
        }
    }

    // Price change renderer: highlights positive returns in green and losses in red
    public static class PriceChangeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            setBorder(new EmptyBorder(0, 10, 0, 10));

            if (!isSelected) {
                setBackground(row % 2 == 0 ? COLOR_CARD_BG : new Color(0x2B, 0x2B, 0x40));
            }

            if (value != null) {
                String valStr = value.toString();
                if (valStr.startsWith("+")) {
                    setForeground(COLOR_ACCENT_GREEN);
                    setFont(FONT_BODY_BOLD);
                } else if (valStr.startsWith("-")) {
                    setForeground(COLOR_ACCENT_RED);
                    setFont(FONT_BODY_BOLD);
                } else {
                    setForeground(COLOR_TEXT_PRIMARY);
                    setFont(FONT_BODY);
                }
            }
            return this;
        }
    }

    // Custom cell renderer for Portfolio Profit & Loss column
    public static class ProfitLossCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            setBorder(new EmptyBorder(0, 10, 0, 10));

            if (!isSelected) {
                setBackground(row % 2 == 0 ? COLOR_CARD_BG : new Color(0x2B, 0x2B, 0x40));
            }

            if (value != null) {
                String valStr = value.toString();
                if (valStr.startsWith("-")) {
                    setForeground(COLOR_ACCENT_RED);
                    setFont(FONT_BODY_BOLD);
                } else if (valStr.equals("$0.00")) {
                    setForeground(COLOR_TEXT_PRIMARY);
                    setFont(FONT_BODY);
                } else {
                    setForeground(COLOR_ACCENT_GREEN);
                    setFont(FONT_BODY_BOLD);
                }
            }
            return this;
        }
    }

    // Custom Text Field (Inherits customized design)
    public static class ModernTextField extends JTextField implements FocusListener {
        private final String placeholder;
        private boolean isShowingPlaceholder;
        private static final Color BORDER_COLOR = new Color(0x31, 0x32, 0x44);
        private static final Color BORDER_FOCUS_COLOR = COLOR_ACCENT_BLUE;

        public ModernTextField(String placeholder) {
            this.placeholder = placeholder;
            this.isShowingPlaceholder = true;
            
            setOpaque(false);
            setForeground(COLOR_TEXT_MUTED);
            setText(placeholder);
            setFont(FONT_BODY);
            setMargin(new Insets(8, 12, 8, 12));
            setCaretColor(COLOR_TEXT_PRIMARY);
            
            setBorder(new EmptyBorder(8, 12, 8, 12));
            addFocusListener(this);
        }

        @Override
        public String getText() {
            return isShowingPlaceholder ? "" : super.getText();
        }

        @Override
        public void setText(String t) {
            super.setText(t);
            if (t != null && !t.isEmpty()) {
                isShowingPlaceholder = false;
                setForeground(COLOR_TEXT_PRIMARY);
            } else {
                reset();
            }
        }

        public void reset() {
            isShowingPlaceholder = true;
            setText("");
            super.setText(placeholder);
            setForeground(COLOR_TEXT_MUTED);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            g2.setColor(COLOR_INPUT_BG);
            g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            
            if (hasFocus()) {
                g2.setColor(BORDER_FOCUS_COLOR);
                g2.setStroke(new BasicStroke(1.5f));
            } else {
                g2.setColor(BORDER_COLOR);
                g2.setStroke(new BasicStroke(1.0f));
            }
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public void focusGained(FocusEvent e) {
            if (isShowingPlaceholder) {
                isShowingPlaceholder = false;
                super.setText("");
                setForeground(COLOR_TEXT_PRIMARY);
            }
            repaint();
        }

        @Override
        public void focusLost(FocusEvent e) {
            if (super.getText().isEmpty()) {
                reset();
            }
            repaint();
        }
    }

    // Custom Rounded Border
    public static class RoundedBorder extends AbstractBorder {
        private final int radius;
        private final Color color;

        public RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1, height - 1, radius, radius));
            g2.dispose();
        }
    }

    // Modern styled Button (Rounded and hover-reactive)
    public static class ModernButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private boolean isHovered = false;

        public ModernButton(String text, Color baseColor) {
            super(text);
            this.baseColor = baseColor;
            
            int r = Math.max(0, Math.min(255, baseColor.getRed() + 20));
            int g = Math.max(0, Math.min(255, baseColor.getGreen() + 20));
            int b = Math.max(0, Math.min(255, baseColor.getBlue() + 20));
            this.hoverColor = new Color(r, g, b);

            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(new Color(0x11, 0x11, 0x1B)); // dark text on bright button
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(140, 36));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    setForeground(COLOR_TEXT_PRIMARY);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    setForeground(new Color(0x11, 0x11, 0x1B));
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            if (isHovered) {
                g2.setColor(hoverColor);
            } else {
                g2.setColor(baseColor);
            }
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Main Method
    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale", "1.0");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            StockTradingApp app = new StockTradingApp();
            app.setVisible(true);
        });
    }
}
