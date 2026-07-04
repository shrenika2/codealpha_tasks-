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
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class GradeTrackerApp extends JFrame {

    // Theme Color Palette (Catppuccin Mocha inspired)
    private static final Color COLOR_BG = new Color(0x1E, 0x1E, 0x2E);         // Base dark
    private static final Color COLOR_CARD_BG = new Color(0x25, 0x25, 0x38);    // Lighter dark container
    private static final Color COLOR_TEXT_PRIMARY = new Color(0xCD, 0xD6, 0xF4); // Bright text
    private static final Color COLOR_TEXT_MUTED = new Color(0xA6, 0xAD, 0xC8);  // Subtitle/gray text
    private static final Color COLOR_ACCENT_BLUE = new Color(0x89, 0xB4, 0xFA); // Primary Blue
    private static final Color COLOR_ACCENT_GREEN = new Color(0xA6, 0xE3, 0xA1); // Green (Success/High)
    private static final Color COLOR_ACCENT_RED = new Color(0xF3, 0x8B, 0xA8);   // Red (Danger/Low)
    private static final Color COLOR_ACCENT_YELLOW = new Color(0xF9, 0xE2, 0xAF);// Yellow (Warning)
    private static final Color COLOR_ACCENT_ORANGE = new Color(0xFA, 0xB3, 0x87);// Orange

    // Modern Fonts
    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_VALUE = new Font("Segoe UI", Font.BOLD, 28);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    // Business Logic Manager
    private final GradeManager gradeManager = new GradeManager();

    // UI Components
    private ModernTextField txtName;
    private ModernTextField txtScore;
    private ModernTextField txtSearch;
    private JTable tableStudents;
    private DefaultTableModel tableModel;

    // Stat Cards
    private StatCard cardAverage;
    private StatCard cardHighest;
    private StatCard cardLowest;
    private StatCard cardTotalStudents;

    // Selection Tracking
    private int selectedRowIndex = -1;

    public GradeTrackerApp() {
        super("Student Grade Tracker");
        initComponents();
        setupLayout();
        loadDemoData();
        updateDashboard();
    }

    private void initComponents() {
        // Table Columns: ID, Name, Score, Grade
        String[] columnNames = {"ID", "Student Name", "Score (%)", "Letter Grade"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // read-only table cells
            }
        };

        tableStudents = new JTable(tableModel);
        tableStudents.setBackground(COLOR_CARD_BG);
        tableStudents.setForeground(COLOR_TEXT_PRIMARY);
        tableStudents.setGridColor(new Color(0x31, 0x32, 0x44));
        tableStudents.setFont(FONT_BODY);
        tableStudents.setRowHeight(32);
        tableStudents.setSelectionBackground(new Color(0x45, 0x47, 0x5A));
        tableStudents.setSelectionForeground(COLOR_TEXT_PRIMARY);
        tableStudents.setShowVerticalLines(false);
        tableStudents.setFocusable(false);

        // Custom cell renderers for padding and grade badge colors
        tableStudents.setDefaultRenderer(Object.class, new StudentTableRenderer());

        // Header Customization
        JTableHeader header = tableStudents.getTableHeader();
        header.setBackground(new Color(0x11, 0x11, 0x1B));
        header.setForeground(COLOR_TEXT_PRIMARY);
        header.setFont(FONT_BODY_BOLD);
        header.setPreferredSize(new Dimension(header.getWidth(), 38));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);

        // Forms
        txtName = new ModernTextField("Enter Student Name");
        txtScore = new ModernTextField("Enter Score (0-100)");
        txtSearch = new ModernTextField("Search student by name...");

        // Cards
        cardTotalStudents = new StatCard("TOTAL STUDENTS", "0", "Records managed", COLOR_ACCENT_BLUE);
        cardAverage = new StatCard("AVERAGE SCORE", "N/A", "Class performance", COLOR_ACCENT_YELLOW);
        cardHighest = new StatCard("HIGHEST SCORE", "N/A", "Top achiever", COLOR_ACCENT_GREEN);
        cardLowest = new StatCard("LOWEST SCORE", "N/A", "Needs assistance", COLOR_ACCENT_RED);

        // Document Listener for Search Bar (real-time filtering)
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filterTable(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filterTable(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filterTable(); }
        });

        // Table Selection Listener
        tableStudents.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = tableStudents.getSelectedRow();
                if (selectedRow != -1) {
                    selectedRowIndex = tableStudents.convertRowIndexToModel(selectedRow);
                    String id = (String) tableModel.getValueAt(selectedRowIndex, 0);
                    Student st = gradeManager.findStudentById(id);
                    if (st != null) {
                        txtName.setText(st.getName());
                        txtScore.setText(String.valueOf((int) st.getScore()));
                    }
                }
            }
        });
    }

    private void setupLayout() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 680);
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);

        // Set Main Content Pane
        JPanel mainPane = new JPanel(new BorderLayout(15, 15));
        mainPane.setBackground(COLOR_BG);
        mainPane.setBorder(new EmptyBorder(15, 20, 15, 20));
        setContentPane(mainPane);

        // 1. TOP HEADER PANEL
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JLabel lblTitle = new JLabel("STUDENT GRADE TRACKER");
        lblTitle.setFont(FONT_HEADER);
        lblTitle.setForeground(COLOR_TEXT_PRIMARY);
        headerPanel.add(lblTitle, BorderLayout.WEST);

        // Search Bar container (to restrict its width)
        JPanel searchContainer = new JPanel(new BorderLayout());
        searchContainer.setOpaque(false);
        txtSearch.setPreferredSize(new Dimension(220, 36));
        searchContainer.add(txtSearch, BorderLayout.EAST);
        headerPanel.add(searchContainer, BorderLayout.EAST);

        mainPane.add(headerPanel, BorderLayout.NORTH);

        // 2. CENTER CONTENT SPLIT
        JPanel centerPanel = new JPanel(new BorderLayout(15, 15));
        centerPanel.setOpaque(false);

        // Left Form Panel
        RoundedPanel formPanel = new RoundedPanel(16, COLOR_CARD_BG);
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        formPanel.setPreferredSize(new Dimension(280, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblFormTitle = new JLabel("Student Information");
        lblFormTitle.setFont(FONT_TITLE);
        lblFormTitle.setForeground(COLOR_TEXT_PRIMARY);
        gbc.gridy = 0;
        formPanel.add(lblFormTitle, gbc);

        JSeparator formSeparator = new JSeparator();
        formSeparator.setForeground(new Color(0x31, 0x32, 0x44));
        gbc.gridy = 1;
        formPanel.add(formSeparator, gbc);

        JLabel lblName = new JLabel("NAME");
        lblName.setFont(FONT_SUBTITLE);
        lblName.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 2;
        formPanel.add(lblName, gbc);

        gbc.gridy = 3;
        formPanel.add(txtName, gbc);

        JLabel lblScore = new JLabel("GRADE / SCORE (0 - 100)");
        lblScore.setFont(FONT_SUBTITLE);
        lblScore.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 4;
        formPanel.add(lblScore, gbc);

        gbc.gridy = 5;
        formPanel.add(txtScore, gbc);

        // Space filler
        gbc.weighty = 1.0;
        gbc.gridy = 6;
        formPanel.add(Box.createGlue(), gbc);
        gbc.weighty = 0.0;

        // Form Buttons
        ModernButton btnAdd = new ModernButton("Add Student", COLOR_ACCENT_BLUE);
        btnAdd.addActionListener(e -> addStudentAction());
        gbc.gridy = 7;
        formPanel.add(btnAdd, gbc);

        ModernButton btnUpdate = new ModernButton("Update Selected", new Color(0x45, 0x47, 0x5A));
        btnUpdate.addActionListener(e -> updateStudentAction());
        gbc.gridy = 8;
        formPanel.add(btnUpdate, gbc);

        ModernButton btnDelete = new ModernButton("Delete Selected", COLOR_ACCENT_RED);
        btnDelete.addActionListener(e -> deleteStudentAction());
        gbc.gridy = 9;
        formPanel.add(btnDelete, gbc);

        ModernButton btnClear = new ModernButton("Clear Selection", new Color(0x31, 0x32, 0x44));
        btnClear.addActionListener(e -> clearForm());
        gbc.gridy = 10;
        formPanel.add(btnClear, gbc);

        centerPanel.add(formPanel, BorderLayout.WEST);

        // Right Main Content Panel (Cards on top, Table below)
        JPanel rightContentPanel = new JPanel(new BorderLayout(15, 15));
        rightContentPanel.setOpaque(false);

        // Cards Panel
        JPanel cardsGrid = new JPanel(new GridLayout(1, 4, 15, 0));
        cardsGrid.setOpaque(false);
        cardsGrid.setPreferredSize(new Dimension(0, 110));
        cardsGrid.add(cardTotalStudents);
        cardsGrid.add(cardAverage);
        cardsGrid.add(cardHighest);
        cardsGrid.add(cardLowest);
        rightContentPanel.add(cardsGrid, BorderLayout.NORTH);

        // Table Panel
        RoundedPanel tablePanel = new RoundedPanel(16, COLOR_CARD_BG);
        tablePanel.setLayout(new BorderLayout());
        tablePanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JScrollPane scrollPane = new JScrollPane(tableStudents);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);

        // Customize Scrollbar visual appearance
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        scrollPane.getVerticalScrollBar().setBackground(COLOR_CARD_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        rightContentPanel.add(tablePanel, BorderLayout.CENTER);

        centerPanel.add(rightContentPanel, BorderLayout.CENTER);
        mainPane.add(centerPanel, BorderLayout.CENTER);

        // 3. BOTTOM CONTROL PANEL
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setOpaque(false);

        JPanel footerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footerLeft.setOpaque(false);
        JLabel lblStatus = new JLabel("Class Summary Report system ready.");
        lblStatus.setFont(FONT_SUBTITLE);
        lblStatus.setForeground(COLOR_TEXT_MUTED);
        footerLeft.add(lblStatus);
        bottomPanel.add(footerLeft, BorderLayout.WEST);

        JPanel footerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footerRight.setOpaque(false);

        ModernButton btnDemoData = new ModernButton("Load Demo Data", new Color(0x31, 0x32, 0x44));
        btnDemoData.addActionListener(e -> loadDemoData());
        footerRight.add(btnDemoData);

        ModernButton btnExport = new ModernButton("Export Summary Report", COLOR_ACCENT_BLUE);
        btnExport.addActionListener(e -> exportSummaryReport());
        footerRight.add(btnExport);

        ModernButton btnExit = new ModernButton("Exit", COLOR_ACCENT_RED);
        btnExit.addActionListener(e -> System.exit(0));
        footerRight.add(btnExit);

        bottomPanel.add(footerRight, BorderLayout.EAST);
        mainPane.add(bottomPanel, BorderLayout.SOUTH);
    }

    private void addStudentAction() {
        String name = txtName.getText().trim();
        String scoreStr = txtScore.getText().trim();

        if (name.isEmpty() || name.equals("Enter Student Name")) {
            showError("Please enter a valid student name.");
            return;
        }

        double score;
        try {
            score = Double.parseDouble(scoreStr);
            if (score < 0 || score > 100) {
                showError("Grade score must be between 0 and 100.");
                return;
            }
        } catch (NumberFormatException e) {
            showError("Please enter a valid numeric grade score.");
            return;
        }

        Student s = new Student(name, score);
        gradeManager.addStudent(s);
        refreshTable();
        updateDashboard();
        clearForm();
    }

    private void updateStudentAction() {
        if (selectedRowIndex == -1) {
            showError("No student selected. Please select a student from the table first.");
            return;
        }

        String name = txtName.getText().trim();
        String scoreStr = txtScore.getText().trim();

        if (name.isEmpty() || name.equals("Enter Student Name")) {
            showError("Please enter a valid student name.");
            return;
        }

        double score;
        try {
            score = Double.parseDouble(scoreStr);
            if (score < 0 || score > 100) {
                showError("Grade score must be between 0 and 100.");
                return;
            }
        } catch (NumberFormatException e) {
            showError("Please enter a valid numeric grade score.");
            return;
        }

        String targetId = (String) tableModel.getValueAt(selectedRowIndex, 0);
        Student existing = gradeManager.findStudentById(targetId);
        if (existing != null) {
            existing.setName(name);
            existing.setScore(score);
            refreshTable();
            updateDashboard();
            clearForm();
        }
    }

    private void deleteStudentAction() {
        if (selectedRowIndex == -1) {
            showError("No student selected. Please select a student from the table to delete.");
            return;
        }

        int response = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete the selected student?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (response == JOptionPane.YES_OPTION) {
            String targetId = (String) tableModel.getValueAt(selectedRowIndex, 0);
            gradeManager.removeStudentById(targetId);
            refreshTable();
            updateDashboard();
            clearForm();
        }
    }

    private void clearForm() {
        txtName.reset();
        txtScore.reset();
        tableStudents.clearSelection();
        selectedRowIndex = -1;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Student s : gradeManager.getStudents()) {
            tableModel.addRow(new Object[]{s.getId(), s.getName(), s.getScoreFormatted(), s.getLetterGrade()});
        }
    }

    private void filterTable() {
        String query = txtSearch.getText().trim().toLowerCase();
        if (query.equals("search student by name...") || query.isEmpty()) {
            refreshTable();
            return;
        }

        tableModel.setRowCount(0);
        for (Student s : gradeManager.getStudents()) {
            if (s.getName().toLowerCase().contains(query)) {
                tableModel.addRow(new Object[]{s.getId(), s.getName(), s.getScoreFormatted(), s.getLetterGrade()});
            }
        }
    }

    private void updateDashboard() {
        int count = gradeManager.getStudents().size();
        cardTotalStudents.setValue(String.valueOf(count));

        if (count == 0) {
            cardAverage.setValue("N/A");
            cardAverage.setSubtext("No students registered");
            cardHighest.setValue("N/A");
            cardHighest.setSubtext("No students registered");
            cardLowest.setValue("N/A");
            cardLowest.setSubtext("No students registered");
            return;
        }

        DecimalFormat df = new DecimalFormat("0.0");
        double avg = gradeManager.calculateAverage();
        cardAverage.setValue(df.format(avg) + "%");
        cardAverage.setSubtext("Grade Letter: " + Student.computeLetterGrade(avg));

        Student topStudent = gradeManager.getHighestScoringStudent();
        if (topStudent != null) {
            cardHighest.setValue(df.format(topStudent.getScore()) + "%");
            cardHighest.setSubtext(truncateString(topStudent.getName(), 16));
        }

        Student bottomStudent = gradeManager.getLowestScoringStudent();
        if (bottomStudent != null) {
            cardLowest.setValue(df.format(bottomStudent.getScore()) + "%");
            cardLowest.setSubtext(truncateString(bottomStudent.getName(), 16));
        }
    }

    private void loadDemoData() {
        gradeManager.clear();
        gradeManager.addStudent(new Student("Alice Johnson", 94.5));
        gradeManager.addStudent(new Student("Bob Smith", 78.0));
        gradeManager.addStudent(new Student("Charlie Brown", 58.5));
        gradeManager.addStudent(new Student("Diana Prince", 91.0));
        gradeManager.addStudent(new Student("Ethan Hunt", 83.2));
        gradeManager.addStudent(new Student("Fiona Gallagher", 72.5));
        gradeManager.addStudent(new Student("George Costanza", 42.0));
        
        refreshTable();
        updateDashboard();
    }

    private void exportSummaryReport() {
        if (gradeManager.getStudents().isEmpty()) {
            showError("No data available to generate a report.");
            return;
        }

        String report = generateReportText();

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Summary Report");
        fileChooser.setSelectedFile(new File("student_grade_report.txt"));
        
        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            try (FileWriter writer = new FileWriter(fileToSave)) {
                writer.write(report);
                JOptionPane.showMessageDialog(this,
                        "Report exported successfully to:\n" + fileToSave.getAbsolutePath(),
                        "Export Successful",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                showError("Failed to save the report file.\n" + ex.getMessage());
            }
        }
    }

    private String generateReportText() {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================\n");
        sb.append("            STUDENT GRADE TRACKER REPORT            \n");
        sb.append("====================================================\n");
        sb.append("Generated on: ").append(new java.util.Date()).append("\n\n");

        sb.append(String.format("Total Students: %d\n", gradeManager.getStudents().size()));
        
        DecimalFormat df = new DecimalFormat("0.0");
        double avg = gradeManager.calculateAverage();
        sb.append(String.format("Average Score : %s%% (%s)\n", df.format(avg), Student.computeLetterGrade(avg)));

        Student highest = gradeManager.getHighestScoringStudent();
        if (highest != null) {
            sb.append(String.format("Highest Score : %s%% by %s\n", df.format(highest.getScore()), highest.getName()));
        }

        Student lowest = gradeManager.getLowestScoringStudent();
        if (lowest != null) {
            sb.append(String.format("Lowest Score  : %s%% by %s\n", df.format(lowest.getScore()), lowest.getName()));
        }
        sb.append("\n");

        // Grade Distribution
        sb.append("Grade Distribution:\n");
        for (String g : new String[]{"A", "B", "C", "D", "F"}) {
            long count = gradeManager.getStudents().stream().filter(s -> s.getLetterGrade().equals(g)).count();
            sb.append(String.format("  - Grade %s: %d student(s)\n", g, count));
        }
        sb.append("\n");

        sb.append("Student Records Details:\n");
        sb.append("----------------------------------------------------\n");
        sb.append(String.format("%-10s | %-25s | %-8s | %-5s\n", "ID", "Student Name", "Score %", "Grade"));
        sb.append("----------------------------------------------------\n");
        for (Student s : gradeManager.getStudents()) {
            sb.append(String.format("%-10s | %-25s | %-8s | %-5s\n", 
                    s.getId(), 
                    truncateString(s.getName(), 25), 
                    s.getScoreFormatted(), 
                    s.getLetterGrade()));
        }
        sb.append("====================================================\n");
        return sb.toString();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation / Error", JOptionPane.ERROR_MESSAGE);
    }

    private String truncateString(String original, int length) {
        if (original == null) return "";
        if (original.length() <= length) return original;
        return original.substring(0, length - 3) + "...";
    }

    // ==========================================
    // INNER CLASSES: MODELS AND UI CUSTOMIZATION
    // ==========================================

    // Student Data Model
    public static class Student {
        private static int counter = 1000;
        private final String id;
        private String name;
        private double score;

        public Student(String name, double score) {
            this.id = "ST" + (++counter);
            this.name = name;
            this.score = score;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }

        public String getScoreFormatted() {
            DecimalFormat df = new DecimalFormat("0.0");
            return df.format(score);
        }

        public String getLetterGrade() {
            return computeLetterGrade(this.score);
        }

        public static String computeLetterGrade(double sc) {
            if (sc >= 90.0) return "A";
            if (sc >= 80.0) return "B";
            if (sc >= 70.0) return "C";
            if (sc >= 60.0) return "D";
            return "F";
        }
    }

    // Business Logic Manager
    public static class GradeManager {
        private final List<Student> students = new ArrayList<>();

        public void addStudent(Student s) {
            students.add(s);
        }

        public void clear() {
            students.clear();
        }

        public List<Student> getStudents() {
            return students;
        }

        public Student findStudentById(String id) {
            return students.stream()
                    .filter(s -> s.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }

        public void removeStudentById(String id) {
            students.removeIf(s -> s.getId().equals(id));
        }

        public double calculateAverage() {
            if (students.isEmpty()) return 0;
            double sum = 0;
            for (Student s : students) {
                sum += s.getScore();
            }
            return sum / students.size();
        }

        public Student getHighestScoringStudent() {
            return students.stream()
                    .max(Comparator.comparingDouble(Student::getScore))
                    .orElse(null);
        }

        public Student getLowestScoringStudent() {
            return students.stream()
                    .min(Comparator.comparingDouble(Student::getScore))
                    .orElse(null);
        }
    }

    // Custom Rounded Panel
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

        public void setSubtext(String sub) {
            lblSubtext.setText(sub);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            // Draw a subtle vertical colored accent bar on the left edge of the card
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(themeColor);
            g2.fill(new RoundRectangle2D.Double(4, 15, 4, getHeight() - 30, 2, 2));
            g2.dispose();
        }
    }

    // Custom Table Cell Renderer (adds nice inner paddings and colored grade tags)
    public class StudentTableRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            // Set cell alignments and custom paddings
            setBorder(new EmptyBorder(0, 10, 0, 10));

            // Grid zebra striping
            if (!isSelected) {
                if (row % 2 == 0) {
                    setBackground(COLOR_CARD_BG);
                } else {
                    setBackground(new Color(0x2B, 0x2B, 0x40));
                }
                setForeground(COLOR_TEXT_PRIMARY);
            }

            // Grade column styling (Column index 3)
            if (column == 3 && value != null) {
                String grade = value.toString();
                switch (grade) {
                    case "A":
                        setForeground(COLOR_ACCENT_GREEN);
                        setFont(FONT_BODY_BOLD);
                        break;
                    case "B":
                        setForeground(COLOR_ACCENT_BLUE);
                        setFont(FONT_BODY_BOLD);
                        break;
                    case "C":
                        setForeground(COLOR_ACCENT_YELLOW);
                        setFont(FONT_BODY_BOLD);
                        break;
                    case "D":
                        setForeground(COLOR_ACCENT_ORANGE);
                        setFont(FONT_BODY_BOLD);
                        break;
                    default:
                        setForeground(COLOR_ACCENT_RED);
                        setFont(FONT_BODY_BOLD);
                        break;
                }
            } else {
                setFont(FONT_BODY);
            }

            return this;
        }
    }

    // Modern Rounded JTextField with Placeholder text support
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
            
            // Round border setup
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
            
            // Draw background
            g2.setColor(new Color(0x18, 0x18, 0x25));
            g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            
            // Draw border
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
            
            // Calculate hover color: slightly lighter/darker
            int r = Math.max(0, Math.min(255, baseColor.getRed() + 20));
            int g = Math.max(0, Math.min(255, baseColor.getGreen() + 20));
            int b = Math.max(0, Math.min(255, baseColor.getBlue() + 20));
            this.hoverColor = new Color(r, g, b);

            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(new Color(0x11, 0x11, 0x1B)); // Dark text on bright button color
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
            
            // Background fill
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
        // Set system properties for better rendering
        System.setProperty("sun.java2d.uiScale", "1.0");

        try {
            // Set basic System look and feel to keep platform-specific properties correct,
            // but we customized completely anyway.
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            GradeTrackerApp app = new GradeTrackerApp();
            app.setVisible(true);
        });
    }
}
