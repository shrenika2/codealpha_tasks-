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
import java.util.*;
import java.util.List;

public class HotelReservationApp extends JFrame {

    // Theme Color Palette (Catppuccin Mocha inspired)
    private static final Color COLOR_BG = new Color(0x1E, 0x1E, 0x2E);          // Base dark
    private static final Color COLOR_CARD_BG = new Color(0x25, 0x25, 0x38);     // Card containers
    private static final Color COLOR_INPUT_BG = new Color(0x11, 0x11, 0x1B);    // Pitch dark inputs
    private static final Color COLOR_TEXT_PRIMARY = new Color(0xCD, 0xD6, 0xF4);  // White text
    private static final Color COLOR_TEXT_MUTED = new Color(0xA6, 0xAD, 0xC8);   // Muted gray text
    private static final Color COLOR_ACCENT_BLUE = new Color(0x89, 0xB4, 0xFA);  // Standard blue
    private static final Color COLOR_ACCENT_GREEN = new Color(0xA6, 0xE3, 0xA1); // Success green
    private static final Color COLOR_ACCENT_RED = new Color(0xF3, 0x8B, 0xA8);    // Occupied red
    private static final Color COLOR_ACCENT_YELLOW = new Color(0xF9, 0xE2, 0xAF); // Deluxe yellow
    private static final Color COLOR_ACCENT_PURPLE = new Color(0xCBA6F7);       // Suite purple

    // Typography
    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_VALUE = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private static final String HOTEL_FILE = "hotel_data.txt";
    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("$#,##0.00");

    // Hotel Database State
    private final List<Room> rooms = new ArrayList<>();
    private final Map<String, Room> roomLookup = new HashMap<>();
    private final List<Reservation> reservations = new ArrayList<>();

    // UI Components
    private JTable tableRooms;
    private DefaultTableModel modelRooms;
    private JTable tableBookings;
    private DefaultTableModel modelBookings;

    // Filters
    private JComboBox<String> comboFilterCategory;
    private JComboBox<String> comboFilterStatus;

    // Stat Cards
    private StatCard cardTotalRooms;
    private StatCard cardOccupancy;
    private StatCard cardRevenue;

    // Booking form elements
    private ModernTextField txtBookRoom;
    private ModernTextField txtGuestName;
    private JComboBox<Integer> comboNights;
    private JLabel lblTotalCost;

    public HotelReservationApp() {
        super("Grand Horizon Hotel Management System");
        initializeDatabase();
        initComponents();
        setupLayout();
        loadHotelData();
        updateDashboard();
    }

    private void initializeDatabase() {
        // Pre-populating rooms database
        rooms.add(new Room("101", "Standard", 100.00));
        rooms.add(new Room("102", "Standard", 100.00));
        rooms.add(new Room("103", "Standard", 100.00));
        rooms.add(new Room("104", "Standard", 100.00));
        rooms.add(new Room("105", "Standard", 100.00));

        rooms.add(new Room("201", "Deluxe", 180.00));
        rooms.add(new Room("202", "Deluxe", 180.00));
        rooms.add(new Room("203", "Deluxe", 180.00));
        rooms.add(new Room("204", "Deluxe", 180.00));

        rooms.add(new Room("301", "Suite", 350.00));
        rooms.add(new Room("302", "Suite", 350.00));
        rooms.add(new Room("303", "Suite", 350.00));

        for (Room r : rooms) {
            roomLookup.put(r.getRoomNumber(), r);
        }
    }

    private void initComponents() {
        // 1. Rooms Table
        String[] roomCols = {"Room #", "Category", "Rate / Night", "Availability"};
        modelRooms = new DefaultTableModel(roomCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tableRooms = new JTable(modelRooms);
        styleTable(tableRooms);
        tableRooms.getColumnModel().getColumn(3).setCellRenderer(new RoomStatusRenderer());

        // Room Selection -> autofills booking panel
        tableRooms.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableRooms.getSelectedRow();
                if (row != -1) {
                    String rm = (String) modelRooms.getValueAt(row, 0);
                    txtBookRoom.setText(rm);
                    calculateBookingCost();
                }
            }
        });

        // 2. Active Bookings Table
        String[] bookingCols = {"Booking ID", "Guest Name", "Room", "Category", "Nights", "Total Price"};
        modelBookings = new DefaultTableModel(bookingCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tableBookings = new JTable(modelBookings);
        styleTable(tableBookings);

        // 3. Filters
        comboFilterCategory = new JComboBox<>(new String[]{"All Categories", "Standard", "Deluxe", "Suite"});
        styleComboBox(comboFilterCategory);
        comboFilterCategory.addActionListener(e -> filterRooms());

        comboFilterStatus = new JComboBox<>(new String[]{"All Statuses", "Available", "Booked"});
        styleComboBox(comboFilterStatus);
        comboFilterStatus.addActionListener(e -> filterRooms());

        // 4. Booking inputs
        txtBookRoom = new ModernTextField("Selected Room");
        txtBookRoom.setEditable(false); // Filled only by clicking table row
        txtGuestName = new ModernTextField("Guest Full Name");
        
        Integer[] nightsOpts = {1, 2, 3, 4, 5, 6, 7, 10, 14, 21};
        comboNights = new JComboBox<>(nightsOpts);
        styleComboBox(comboNights);
        comboNights.addActionListener(e -> calculateBookingCost());

        lblTotalCost = new JLabel("Total Booking Cost: $0.00");
        lblTotalCost.setFont(FONT_BODY_BOLD);
        lblTotalCost.setForeground(COLOR_TEXT_MUTED);

        // 5. Stat Cards
        cardTotalRooms = new StatCard("TOTAL ROOMS", "12 Rooms", "Grand inventory", COLOR_ACCENT_BLUE);
        cardOccupancy = new StatCard("OCCUPANCY RATE", "0.0%", "Rooms currently booked", COLOR_ACCENT_RED);
        cardRevenue = new StatCard("TOTAL REVENUE", "$0.00", "Simulated revenue generated", COLOR_ACCENT_GREEN);

        // Fill initial table after all filters and UI components are initialized
        filterRooms();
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

    private void styleComboBox(JComboBox<?> combo) {
        combo.setBackground(COLOR_INPUT_BG);
        combo.setForeground(COLOR_TEXT_PRIMARY);
        combo.setFont(FONT_BODY);
        combo.setBorder(BorderFactory.createLineBorder(new Color(0x31, 0x32, 0x44)));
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
        JLabel lblTitle = new JLabel("GRAND HORIZON RESORT SYSTEM");
        lblTitle.setFont(FONT_HEADER);
        lblTitle.setForeground(COLOR_TEXT_PRIMARY);
        headerPanel.add(lblTitle, BorderLayout.WEST);

        JLabel lblSub = new JLabel("Hotel Reception Console | File I/O Persistence");
        lblSub.setFont(FONT_SUBTITLE);
        lblSub.setForeground(COLOR_ACCENT_BLUE);
        headerPanel.add(lblSub, BorderLayout.EAST);
        mainPane.add(headerPanel, BorderLayout.NORTH);

        // Top Statistics Card Grid
        JPanel statsGrid = new JPanel(new GridLayout(1, 3, 15, 0));
        statsGrid.setOpaque(false);
        statsGrid.setPreferredSize(new Dimension(0, 110));
        statsGrid.add(cardTotalRooms);
        statsGrid.add(cardOccupancy);
        statsGrid.add(cardRevenue);
        mainPane.add(statsGrid, BorderLayout.CENTER);

        // Bottom Splits (Inventory + Workspaces)
        JPanel bodySplit = new JPanel(new BorderLayout(15, 15));
        bodySplit.setOpaque(false);
        bodySplit.setPreferredSize(new Dimension(0, 430));

        // Left Room Inventory Panel
        RoundedPanel inventoryPanel = new RoundedPanel(16, COLOR_CARD_BG);
        inventoryPanel.setLayout(new BorderLayout(10, 10));
        inventoryPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        inventoryPanel.setPreferredSize(new Dimension(420, 0));

        // Table Header Panel with Filter options
        JPanel filtersHeader = new JPanel(new BorderLayout(10, 10));
        filtersHeader.setOpaque(false);
        JLabel lblInvTitle = new JLabel("ROOM INVENTORY");
        lblInvTitle.setFont(FONT_TITLE);
        lblInvTitle.setForeground(COLOR_TEXT_PRIMARY);
        filtersHeader.add(lblInvTitle, BorderLayout.NORTH);

        JPanel filterControls = new JPanel(new GridLayout(1, 2, 8, 0));
        filterControls.setOpaque(false);
        filterControls.add(comboFilterCategory);
        filterControls.add(comboFilterStatus);
        filtersHeader.add(filterControls, BorderLayout.CENTER);
        inventoryPanel.add(filtersHeader, BorderLayout.NORTH);

        JScrollPane scrollRooms = new JScrollPane(tableRooms);
        scrollRooms.setBorder(BorderFactory.createEmptyBorder());
        scrollRooms.setOpaque(false);
        scrollRooms.getViewport().setOpaque(false);
        inventoryPanel.add(scrollRooms, BorderLayout.CENTER);
        bodySplit.add(inventoryPanel, BorderLayout.WEST);

        // Right Workspace Tabbed Panel
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(FONT_TITLE);
        tabbedPane.setBackground(COLOR_CARD_BG);
        tabbedPane.setForeground(COLOR_TEXT_MUTED);

        // New Booking Tab Panel
        JPanel panelBookingTab = new JPanel(new GridBagLayout());
        panelBookingTab.setBackground(COLOR_CARD_BG);
        panelBookingTab.setBorder(new EmptyBorder(25, 40, 25, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblRoomNum = new JLabel("SELECTED HOTEL ROOM");
        lblRoomNum.setFont(FONT_SUBTITLE);
        lblRoomNum.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 0;
        panelBookingTab.add(lblRoomNum, gbc);

        gbc.gridy = 1;
        panelBookingTab.add(txtBookRoom, gbc);

        JLabel lblGuestName = new JLabel("GUEST FULL NAME");
        lblGuestName.setFont(FONT_SUBTITLE);
        lblGuestName.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 2;
        panelBookingTab.add(lblGuestName, gbc);

        gbc.gridy = 3;
        panelBookingTab.add(txtGuestName, gbc);

        JLabel lblNights = new JLabel("NUMBER OF NIGHTS STAY");
        lblNights.setFont(FONT_SUBTITLE);
        lblNights.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 4;
        panelBookingTab.add(lblNights, gbc);

        gbc.gridy = 5;
        panelBookingTab.add(comboNights, gbc);

        gbc.gridy = 6;
        panelBookingTab.add(lblTotalCost, gbc);

        ModernButton btnBook = new ModernButton("Book & Simulate Payment", COLOR_ACCENT_BLUE);
        btnBook.addActionListener(e -> bookRoomAction());
        gbc.gridy = 7;
        gbc.insets = new Insets(20, 0, 10, 0);
        panelBookingTab.add(btnBook, gbc);

        tabbedPane.addTab("Reserve Room", panelBookingTab);

        // Manage Reservations Tab Panel
        JPanel panelManageTab = new JPanel(new BorderLayout(10, 10));
        panelManageTab.setBackground(COLOR_CARD_BG);
        panelManageTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollBookings = new JScrollPane(tableBookings);
        scrollBookings.setBorder(BorderFactory.createEmptyBorder());
        scrollBookings.setOpaque(false);
        scrollBookings.getViewport().setOpaque(false);
        panelManageTab.add(scrollBookings, BorderLayout.CENTER);

        // Control buttons
        JPanel bookingsControl = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bookingsControl.setOpaque(false);

        ModernButton btnCancel = new ModernButton("Cancel Selected Booking", COLOR_ACCENT_RED);
        btnCancel.addActionListener(e -> cancelBookingAction());
        bookingsControl.add(btnCancel);
        panelManageTab.add(bookingsControl, BorderLayout.SOUTH);

        tabbedPane.addTab("Manage Reservations", panelManageTab);

        bodySplit.add(tabbedPane, BorderLayout.CENTER);
        mainPane.add(bodySplit, BorderLayout.SOUTH);
    }

    private void filterRooms() {
        String filterCategory = (String) comboFilterCategory.getSelectedItem();
        String filterStatus = (String) comboFilterStatus.getSelectedItem();

        modelRooms.setRowCount(0);
        for (Room r : rooms) {
            boolean matchesCategory = "All Categories".equals(filterCategory) || r.getCategory().equals(filterCategory);
            boolean isBooked = r.isBooked();
            boolean matchesStatus = "All Statuses".equals(filterStatus) 
                    || ("Available".equals(filterStatus) && !isBooked) 
                    || ("Booked".equals(filterStatus) && isBooked);

            if (matchesCategory && matchesStatus) {
                modelRooms.addRow(new Object[]{
                        r.getRoomNumber(),
                        r.getCategory(),
                        CURRENCY_FORMAT.format(r.getPricePerNight()),
                        r.isBooked() ? "Booked" : "Available"
                });
            }
        }
    }

    private void calculateBookingCost() {
        String rmNum = txtBookRoom.getText().trim();
        if (rmNum.isEmpty() || !roomLookup.containsKey(rmNum)) {
            lblTotalCost.setText("Total Booking Cost: $0.00");
            return;
        }

        Room r = roomLookup.get(rmNum);
        int nights = (Integer) comboNights.getSelectedItem();
        double total = r.getPricePerNight() * nights;
        lblTotalCost.setText("Total Booking Cost: " + CURRENCY_FORMAT.format(total));
    }

    private void bookRoomAction() {
        String rmNum = txtBookRoom.getText().trim();
        String guest = txtGuestName.getText().trim();
        int nights = (Integer) comboNights.getSelectedItem();

        if (rmNum.isEmpty() || !roomLookup.containsKey(rmNum)) {
            showError("Please select a room from the inventory table first.");
            return;
        }
        if (guest.isEmpty() || guest.equals("Guest Full Name")) {
            showError("Please enter a valid guest name.");
            return;
        }

        Room room = roomLookup.get(rmNum);
        if (room.isBooked()) {
            showError("Room " + rmNum + " is already occupied. Please choose an available room.");
            return;
        }

        double totalCost = room.getPricePerNight() * nights;

        // Open checkout payment gateway dialog
        PaymentDialog paymentGate = new PaymentDialog(this, totalCost);
        paymentGate.setVisible(true);

        if (paymentGate.isPaymentSuccessful()) {
            // Register Booking
            room.setBooked(true);
            room.setOccupant(guest);

            String bookingId = "BK" + (1000 + reservations.size() + 1);
            Reservation res = new Reservation(bookingId, rmNum, guest, room.getCategory(), nights, totalCost);
            reservations.add(res);

            // Append to table
            modelBookings.addRow(new Object[]{
                    res.getReservationId(),
                    res.getGuestName(),
                    res.getRoomNumber(),
                    res.getCategory(),
                    res.getNights(),
                    CURRENCY_FORMAT.format(res.getTotalPrice())
            });

            filterRooms();
            updateDashboard();
            saveHotelData();

            // Clear inputs
            txtGuestName.reset();
            txtBookRoom.reset();
            lblTotalCost.setText("Total Booking Cost: $0.00");
            tableRooms.clearSelection();

            JOptionPane.showMessageDialog(this, 
                    "Room " + rmNum + " successfully reserved for " + guest + "!\nBooking ID: " + bookingId, 
                    "Reservation Confirmed", 
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void cancelBookingAction() {
        int selectedRow = tableBookings.getSelectedRow();
        if (selectedRow == -1) {
            showError("Please select a reservation from the bookings table to cancel.");
            return;
        }

        int response = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to cancel the selected reservation?",
                "Confirm Cancellation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (response == JOptionPane.YES_OPTION) {
            String bookingId = (String) modelBookings.getValueAt(selectedRow, 0);
            
            Reservation targetRes = null;
            for (Reservation res : reservations) {
                if (res.getReservationId().equals(bookingId)) {
                    targetRes = res;
                    break;
                }
            }

            if (targetRes != null) {
                // Free room
                Room r = roomLookup.get(targetRes.getRoomNumber());
                if (r != null) {
                    r.setBooked(false);
                    r.setOccupant("");
                }

                reservations.remove(targetRes);
                modelBookings.removeRow(selectedRow);

                filterRooms();
                updateDashboard();
                saveHotelData();

                JOptionPane.showMessageDialog(this,
                        "Booking " + bookingId + " has been successfully cancelled.",
                        "Cancellation Complete",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void updateDashboard() {
        int total = rooms.size();
        int bookedCount = 0;
        double rev = 0.0;

        for (Room r : rooms) {
            if (r.isBooked()) bookedCount++;
        }
        for (Reservation res : reservations) {
            rev += res.getTotalPrice();
        }

        double rate = total == 0 ? 0 : ((double) bookedCount / total) * 100;
        DecimalFormat df = new DecimalFormat("0.0");

        cardTotalRooms.setValue(total + " Rooms");
        cardOccupancy.setValue(df.format(rate) + "%");
        cardOccupancy.setSubtext(bookedCount + " of " + total + " Booked");
        cardRevenue.setValue(CURRENCY_FORMAT.format(rev));
    }

    private void saveHotelData() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(HOTEL_FILE))) {
            writer.println("ROOMS");
            for (Room r : rooms) {
                writer.println(r.getRoomNumber() + "," + r.getCategory() + "," + r.getPricePerNight() + "," + r.isBooked() + "," + (r.getOccupant().isEmpty() ? "NONE" : r.getOccupant()));
            }
            writer.println("RESERVATIONS");
            for (Reservation res : reservations) {
                writer.println(res.getReservationId() + "," + res.getRoomNumber() + "," + res.getGuestName() + "," + res.getCategory() + "," + res.getNights() + "," + res.getTotalPrice());
            }
        } catch (IOException e) {
            System.err.println("Failed to save hotel records: " + e.getMessage());
        }
    }

    private void loadHotelData() {
        File file = new File(HOTEL_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            String section = "";

            // Clear defaults if database file is loaded
            rooms.clear();
            roomLookup.clear();
            reservations.clear();
            modelBookings.setRowCount(0);

            while ((line = reader.readLine()) != null) {
                if (line.equals("ROOMS") || line.equals("RESERVATIONS")) {
                    section = line;
                    continue;
                }

                String[] parts = line.split(",");
                if ("ROOMS".equals(section) && parts.length == 5) {
                    String num = parts[0];
                    String cat = parts[1];
                    double price = Double.parseDouble(parts[2]);
                    boolean bk = Boolean.parseBoolean(parts[3]);
                    String occupant = parts[4].equals("NONE") ? "" : parts[4];
                    
                    Room room = new Room(num, cat, price);
                    room.setBooked(bk);
                    room.setOccupant(occupant);
                    rooms.add(room);
                    roomLookup.put(num, room);
                } else if ("RESERVATIONS".equals(section) && parts.length == 6) {
                    String id = parts[0];
                    String num = parts[1];
                    String guest = parts[2];
                    String cat = parts[3];
                    int nights = Integer.parseInt(parts[4]);
                    double total = Double.parseDouble(parts[5]);
                    
                    Reservation res = new Reservation(id, num, guest, cat, nights, total);
                    reservations.add(res);
                    
                    modelBookings.addRow(new Object[]{
                            id, guest, num, cat, nights, CURRENCY_FORMAT.format(total)
                    });
                }
            }

            filterRooms();
        } catch (Exception e) {
            System.err.println("Failed to load hotel database, resetting: " + e.getMessage());
            initializeDatabase();
            filterRooms();
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Operation Failed / Error", JOptionPane.ERROR_MESSAGE);
    }

    // ===========================================
    // INNER CLASSES: MODELS, CUSTOM RENDERERS, ETC.
    // ===========================================

    // Room Entity Model
    public static class Room {
        private final String roomNumber;
        private final String category;
        private final double pricePerNight;
        private boolean isBooked;
        private String occupant = "";

        public Room(String roomNumber, String category, double pricePerNight) {
            this.roomNumber = roomNumber;
            this.category = category;
            this.pricePerNight = pricePerNight;
            this.isBooked = false;
        }

        public String getRoomNumber() { return roomNumber; }
        public String getCategory() { return category; }
        public double getPricePerNight() { return pricePerNight; }
        public boolean isBooked() { return isBooked; }
        public void setBooked(boolean bk) { this.isBooked = bk; }
        public String getOccupant() { return occupant; }
        public void setOccupant(String occupant) { this.occupant = occupant; }
    }

    // Reservation Record Model
    public static class Reservation {
        private final String reservationId;
        private final String roomNumber;
        private final String guestName;
        private final String category;
        private final int nights;
        private final double totalPrice;

        public Reservation(String reservationId, String roomNumber, String guestName, String category, int nights, double totalPrice) {
            this.reservationId = reservationId;
            this.roomNumber = roomNumber;
            this.guestName = guestName;
            this.category = category;
            this.nights = nights;
            this.totalPrice = totalPrice;
        }

        public String getReservationId() { return reservationId; }
        public String getRoomNumber() { return roomNumber; }
        public String getGuestName() { return guestName; }
        public String getCategory() { return category; }
        public int getNights() { return nights; }
        public double getTotalPrice() { return totalPrice; }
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

    // Custom Stat Card Widget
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

        public void setSubtext(String sub) {
            lblSubtext.setText(sub);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(themeColor);
            g2.fill(new RoundRectangle2D.Double(4, 15, 4, getHeight() - 30, 2, 2));
            g2.dispose();
        }
    }

    // Availability Column Cell Renderer
    public static class RoomStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            setBorder(new EmptyBorder(0, 10, 0, 10));

            if (!isSelected) {
                setBackground(row % 2 == 0 ? COLOR_CARD_BG : new Color(0x2B, 0x2B, 0x40));
            }

            if (value != null) {
                String valStr = value.toString();
                if ("Available".equals(valStr)) {
                    setForeground(COLOR_ACCENT_GREEN);
                    setFont(FONT_BODY_BOLD);
                } else {
                    setForeground(COLOR_ACCENT_RED);
                    setFont(FONT_BODY_BOLD);
                }
            }
            return this;
        }
    }

    // Simulated Checkout Payment Gateway Dialog
    public static class PaymentDialog extends JDialog {
        private boolean paymentSuccessful = false;
        private JProgressBar progressBar;
        private JLabel lblProcessStatus;
        private ModernTextField txtCardNum;
        private ModernTextField txtExpiry;
        private ModernTextField txtCvv;
        private ModernButton btnPay;

        public PaymentDialog(JFrame parent, double amount) {
            super(parent, "Simulated Secure Payment Gateway", true);
            setSize(450, 350);
            setLocationRelativeTo(parent);
            setResizable(false);

            JPanel mainPane = new JPanel(new GridBagLayout());
            mainPane.setBackground(COLOR_BG);
            mainPane.setBorder(new EmptyBorder(20, 25, 20, 25));
            setContentPane(mainPane);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(6, 0, 6, 0);
            gbc.gridx = 0;
            gbc.weightx = 1.0;

            JLabel lblTitle = new JLabel("SECURE CHECKOUT");
            lblTitle.setFont(FONT_TITLE);
            lblTitle.setForeground(COLOR_ACCENT_GREEN);
            gbc.gridy = 0;
            mainPane.add(lblTitle, gbc);

            JLabel lblAmount = new JLabel("Amount to charge: " + CURRENCY_FORMAT.format(amount));
            lblAmount.setFont(FONT_VALUE);
            lblAmount.setForeground(COLOR_TEXT_PRIMARY);
            gbc.gridy = 1;
            mainPane.add(lblAmount, gbc);

            txtCardNum = new ModernTextField("16-Digit Card Number");
            gbc.gridy = 2;
            mainPane.add(txtCardNum, gbc);

            JPanel subGrid = new JPanel(new GridLayout(1, 2, 10, 0));
            subGrid.setOpaque(false);
            txtExpiry = new ModernTextField("MM/YY");
            txtCvv = new ModernTextField("CVV");
            subGrid.add(txtExpiry);
            subGrid.add(txtCvv);
            gbc.gridy = 3;
            mainPane.add(subGrid, gbc);

            progressBar = new JProgressBar(0, 100);
            progressBar.setBackground(COLOR_INPUT_BG);
            progressBar.setForeground(COLOR_ACCENT_GREEN);
            progressBar.setStringPainted(false);
            progressBar.setVisible(false);
            progressBar.setPreferredSize(new Dimension(0, 8));
            gbc.gridy = 4;
            mainPane.add(progressBar, gbc);

            lblProcessStatus = new JLabel("🔒 SSL Encrypted Checkout Connection");
            lblProcessStatus.setFont(FONT_SUBTITLE);
            lblProcessStatus.setForeground(COLOR_TEXT_MUTED);
            gbc.gridy = 5;
            mainPane.add(lblProcessStatus, gbc);

            btnPay = new ModernButton("Submit Mock Payment", COLOR_ACCENT_GREEN);
            btnPay.addActionListener(e -> startPaymentSimulation());
            gbc.gridy = 6;
            gbc.insets = new Insets(15, 0, 5, 0);
            mainPane.add(btnPay, gbc);
        }

        private void startPaymentSimulation() {
            String card = txtCardNum.getText().trim();
            String exp = txtExpiry.getText().trim();
            String cvv = txtCvv.getText().trim();

            if (card.length() < 16 || card.equals("16-Digit Card Number")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid 16-digit credit card.", "Card Invalid", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (exp.length() < 5 || exp.equals("MM/YY") || !exp.contains("/")) {
                JOptionPane.showMessageDialog(this, "Please enter expiry date (MM/YY).", "Expiry Invalid", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (cvv.length() < 3 || cvv.equals("CVV")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid CVV.", "CVV Invalid", JOptionPane.ERROR_MESSAGE);
                return;
            }

            btnPay.setEnabled(false);
            txtCardNum.setEnabled(false);
            txtExpiry.setEnabled(false);
            txtCvv.setEnabled(false);
            progressBar.setVisible(true);
            lblProcessStatus.setText("Contacting payment server...");

            // Animate payment gateway validation process using Swing Timer
            javax.swing.Timer timer = new javax.swing.Timer(30, new ActionListener() {
                private int progress = 0;
                @Override
                public void actionPerformed(ActionEvent e) {
                    progress += 2;
                    progressBar.setValue(progress);
                    
                    if (progress == 30) {
                        lblProcessStatus.setText("Authenticating card credentials...");
                    } else if (progress == 65) {
                        lblProcessStatus.setText("Securing transaction channel...");
                    } else if (progress == 85) {
                        lblProcessStatus.setText("Settling funds ledger transfer...");
                    } else if (progress >= 100) {
                        ((javax.swing.Timer) e.getSource()).stop();
                        paymentSuccessful = true;
                        lblProcessStatus.setText("Payment Approved! Finalizing booking...");
                        
                        // Close dialog after 1 second delay
                        new javax.swing.Timer(1000, evt -> dispose()).start();
                    }
                }
            });
            timer.start();
        }

        public boolean isPaymentSuccessful() {
            return paymentSuccessful;
        }
    }

    // Modern Text Field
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

    // Modern Button with Rounded Corners and Hover State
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
            setForeground(new Color(0x11, 0x11, 0x1B)); // Dark text on bright button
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
            HotelReservationApp app = new HotelReservationApp();
            app.setVisible(true);
        });
    }
}
