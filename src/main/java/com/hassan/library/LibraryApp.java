package com.hassan.library;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import java.util.*;
import javax.swing.Timer;

public class LibraryApp extends JFrame {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/smart_library?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "Hassan@123";

    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS = "admin123";

    private static final Color BG_DARK = new Color(11, 17, 30);
    private static final Color CARD_BG = new Color(23, 33, 52);
    private static final Color HEADER_BG = new Color(15, 23, 42);
    private static final Color BORDER_COLOR = new Color(45, 58, 82);
    private static final Color ACCENT_BLUE = new Color(59, 130, 246);
    private static final Color ACCENT_GREEN = new Color(16, 185, 129);
    private static final Color ACCENT_AMBER = new Color(245, 158, 11);
    private static final Color ACCENT_RED = new Color(239, 68, 68);
    private static final Color ACCENT_INDIGO = new Color(99, 102, 241);

    private final ArrayList<Book> inventory = new ArrayList<>();
    private final Queue<Reservation> reservationQueue = new ArrayDeque<>();
    private final Deque<UndoAction> undoStack = new ArrayDeque<>();

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Book ID", "Title", "Author", "Category", "Total Copies", "Available"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel totalLabel = new JLabel("0");
    private final JLabel availableLabel = new JLabel("0");
    private final JLabel queueLabel = new JLabel("0");
    private final JLabel statusTicker = new JLabel("  ●  Connected to Library Server  ");
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{
            "Sort by: Book ID", "Sort by: Title (A–Z)", "Sort by: Available Copies"
    });

    private boolean isAdminMode;
    private JLabel roleBadge;
    private JButton roleSwitchBtn;
    private final java.util.List<JButton> adminOnlyButtons = new ArrayList<>();

    private int displayedTotal = 0;
    private int displayedAvail = 0;
    private int displayedQueue = 0;

    public LibraryApp(boolean adminMode) {
        super("Smart Library Management System");
        this.isAdminMode = adminMode;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1160, 720);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        setIconImage(createAppIcon());
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_DARK);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        styleTable();
        applyRolePermissions();

        try {
            refreshBooks();
            refreshQueueFromDatabase();
        } catch (Exception ex) {
            showError("Database connection failed. Please verify MySQL service and credentials.\n\n" + ex.getMessage());
        }
    }

    private Image createAppIcon() {
        int size = 64;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintBrandLogo(g2, 0, 0, size);
        g2.dispose();
        return img;
    }

    private void paintBrandLogo(Graphics2D g2, int x, int y, int size) {
        GradientPaint gp = new GradientPaint(x, y, ACCENT_BLUE, x + size, y + size, ACCENT_INDIGO);
        g2.setPaint(gp);
        g2.fill(new RoundRectangle2D.Double(x, y, size, size, size * 0.28, size * 0.28));

        g2.setColor(new Color(255, 255, 255, 45));
        g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, size - 1, size - 1, size * 0.28, size * 0.28));

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(Math.max(2f, size * 0.045f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        int pad = (int) (size * 0.24);
        int midX = x + size / 2;
        int topY = y + pad + 2;
        int botY = y + size - pad;

        g2.drawLine(midX, topY + 3, midX, botY);
        g2.drawLine(x + pad, topY, midX, topY + 3);
        g2.drawLine(x + pad, topY, x + pad, botY - 3);
        g2.drawLine(x + pad, botY - 3, midX, botY);

        g2.drawLine(x + size - pad, topY, midX, topY + 3);
        g2.drawLine(x + size - pad, topY, x + size - pad, botY - 3);
        g2.drawLine(x + size - pad, botY - 3, midX, botY);

        g2.setColor(ACCENT_GREEN);
        int dot = Math.max(5, size / 8);
        g2.fillOval(midX - dot / 2, y + (int) (size * 0.14), dot, dot);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(HEADER_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(16, 26, 16, 26)
        ));

        JPanel brandContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brandContainer.setOpaque(false);

        JPanel logoCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBrandLogo(g2, 0, 0, 44);
                g2.dispose();
            }
        };
        logoCanvas.setOpaque(false);
        logoCanvas.setPreferredSize(new Dimension(44, 44));

        JLabel title = new JLabel("Smart Library Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));

        JLabel sub = new JLabel("Catalog, Circulation & Automated Waitlist Portal");
        sub.setForeground(new Color(148, 163, 184));
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 2));
        labels.setOpaque(false);
        labels.add(title);
        labels.add(sub);

        brandContainer.add(logoCanvas);
        brandContainer.add(labels);
        p.add(brandContainer, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        rightControls.setOpaque(false);

        roleBadge = new JLabel();
        roleBadge.setOpaque(true);
        roleBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        roleBadge.setBorder(new EmptyBorder(6, 14, 6, 14));

        roleSwitchBtn = styledButton("Switch Access", new Color(51, 65, 85));
        roleSwitchBtn.addActionListener(e -> toggleRole());

        rightControls.add(roleBadge);
        rightControls.add(roleSwitchBtn);
        p.add(rightControls, BorderLayout.EAST);

        return p;
    }

    private JPanel buildCenter() {
        JPanel outer = new JPanel(new BorderLayout(14, 14));
        outer.setOpaque(false);
        outer.setBorder(new EmptyBorder(16, 24, 10, 24));

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        stats.add(statCard(totalLabel, "TOTAL CATALOG BOOKS", ACCENT_BLUE));
        stats.add(statCard(availableLabel, "AVAILABLE ON SHELF", ACCENT_GREEN));
        stats.add(statCard(queueLabel, "ACTIVE WAITLIST", ACCENT_AMBER));

        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setOpaque(false);
        top.add(stats, BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);

        JPanel leftSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        leftSearch.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search by Book ID, Title, or Author...");
        searchField.setPreferredSize(new Dimension(290, 36));
        searchField.addActionListener(e -> searchBook());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { searchBook(); }
            public void removeUpdate(DocumentEvent e) { searchBook(); }
            public void changedUpdate(DocumentEvent e) { searchBook(); }
        });

        JButton find = styledButton("Search", ACCENT_BLUE);
        find.addActionListener(e -> searchBook());
        JButton reset = styledButton("Reset", new Color(51, 65, 85));
        reset.addActionListener(e -> safeRefresh());

        leftSearch.add(searchField);
        leftSearch.add(find);
        leftSearch.add(reset);

        JPanel rightSort = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        rightSort.setOpaque(false);
        sortCombo.setPreferredSize(new Dimension(195, 36));
        sortCombo.addActionListener(e -> applyMergeSort());
        rightSort.add(sortCombo);

        toolbar.add(leftSearch, BorderLayout.WEST);
        toolbar.add(rightSort, BorderLayout.EAST);
        top.add(toolbar, BorderLayout.SOUTH);

        outer.add(top, BorderLayout.NORTH);

        table.setRowHeight(35);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    Book b = selectedBook();
                    if (b == null) return;
                    if (isAdminMode && b.available > 0) issueBook();
                    else if (b.available == 0) reserveBook();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scroll.getViewport().setBackground(CARD_BG);
        outer.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        actions.setOpaque(false);
        addAdminAction(actions, "+ Add Book", ACCENT_GREEN, this::addBook);
        addAdminAction(actions, "Edit Book", ACCENT_BLUE, this::updateBook);
        addAdminAction(actions, "Delete Book", ACCENT_RED, this::deleteBook);
        addAdminAction(actions, "Issue Book", new Color(5, 150, 105), this::issueBook);
        addAdminAction(actions, "Return Book", new Color(37, 99, 235), this::returnBook);
        addAdminAction(actions, "Active Loans", ACCENT_INDIGO, this::viewActiveLoans);
        addPublicAction(actions, "Reserve Book", new Color(217, 119, 6), this::reserveBook);
        addPublicAction(actions, "View Waitlist", new Color(180, 83, 9), this::viewWaitlistQueue);
        addAdminAction(actions, "Undo Last Action", new Color(190, 24, 93), this::undoLast);

        outer.add(actions, BorderLayout.SOUTH);
        return outer;
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(6, 26, 14, 26));
        p.setOpaque(false);

        JLabel copyright = new JLabel("Smart Library Management System  •  Policy: 1 Active Book / Reservation Per Member");
        copyright.setForeground(new Color(100, 116, 139));
        copyright.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        statusTicker.setOpaque(true);
        statusTicker.setBackground(new Color(16, 185, 129, 30));
        statusTicker.setForeground(ACCENT_GREEN);
        statusTicker.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusTicker.setBorder(new EmptyBorder(4, 10, 4, 10));

        p.add(copyright, BorderLayout.WEST);
        p.add(statusTicker, BorderLayout.EAST);
        return p;
    }

    private void applyRolePermissions() {
        if (isAdminMode) {
            roleBadge.setText("  ADMINISTRATOR  ");
            roleBadge.setBackground(new Color(6, 95, 70));
            roleBadge.setForeground(new Color(167, 243, 208));
            roleSwitchBtn.setText("Switch to Reader View");
        } else {
            roleBadge.setText("  READER / MEMBER  ");
            roleBadge.setBackground(new Color(30, 58, 138));
            roleBadge.setForeground(new Color(191, 219, 254));
            roleSwitchBtn.setText("Admin Sign In");
        }
        for (JButton btn : adminOnlyButtons) {
            btn.setVisible(isAdminMode);
        }
    }

    private void toggleRole() {
        if (isAdminMode) {
            isAdminMode = false;
            applyRolePermissions();
            flashStatus("  ●  Switched to Reader View  ", ACCENT_BLUE);
        } else {
            if (promptAdminLogin(this)) {
                isAdminMode = true;
                applyRolePermissions();
                flashStatus("  ●  Administrator Signed In  ", ACCENT_GREEN);
            }
        }
    }

    private static boolean promptAdminLogin(Component parent) {
        JTextField userField = new JTextField("admin");
        JPasswordField passField = new JPasswordField();
        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.add(new JLabel("Username:"));
        panel.add(userField);
        panel.add(new JLabel("Password:"));
        panel.add(passField);
        panel.add(new JLabel("Default Login:"));
        JLabel hint = new JLabel("admin / admin123");
        hint.setForeground(new Color(148, 163, 184));
        panel.add(hint);

        int res = JOptionPane.showConfirmDialog(parent, panel, "Administrator Sign In", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String u = userField.getText().trim();
            String p = new String(passField.getPassword());
            if (ADMIN_USER.equals(u) && ADMIN_PASS.equals(p)) {
                return true;
            } else {
                JOptionPane.showMessageDialog(parent, "Invalid username or password.", "Authentication Failed", JOptionPane.ERROR_MESSAGE);
            }
        }
        return false;
    }

    private JPanel statCard(JLabel value, String heading, Color accent) {
        JPanel p = new JPanel(new BorderLayout(4, 6));
        p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JLabel h = new JLabel(heading);
        h.setForeground(new Color(148, 163, 184));
        h.setFont(new Font("Segoe UI", Font.BOLD, 11));

        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        value.setForeground(Color.WHITE);

        p.add(h, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JButton styledButton(String text, Color baseColor) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setBackground(baseColor);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9, 14, 9, 14));

        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(baseColor.brighter()); }
            @Override public void mouseExited(MouseEvent e) { b.setBackground(baseColor); }
        });
        return b;
    }

    private void addAdminAction(JPanel p, String name, Color color, Runnable r) {
        JButton b = styledButton(name, color);
        b.addActionListener(e -> r.run());
        adminOnlyButtons.add(b);
        p.add(b);
    }

    private void addPublicAction(JPanel p, String name, Color color, Runnable r) {
        JButton b = styledButton(name, color);
        b.addActionListener(e -> r.run());
        p.add(b);
    }

    private void styleTable() {
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setBackground(HEADER_BG);
        table.getTableHeader().setForeground(new Color(226, 232, 240));
        table.setBackground(CARD_BG);
        table.setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(37, 99, 235));
        table.setSelectionForeground(Color.WHITE);
        table.setGridColor(BORDER_COLOR);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        table.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);

        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                lbl.setHorizontalAlignment(JLabel.CENTER);
                int avail = Integer.parseInt(val.toString());
                if (!isSel) {
                    lbl.setForeground(avail > 0 ? ACCENT_GREEN : ACCENT_RED);
                    lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                }
                return lbl;
            }
        });
    }

    private void applyMergeSort() {
        if (inventory.isEmpty()) return;
        int choice = sortCombo.getSelectedIndex();
        ArrayList<Book> sortedList = mergeSort(new ArrayList<>(inventory), choice);

        model.setRowCount(0);
        for (Book b : sortedList) {
            model.addRow(new Object[]{b.id, b.title, b.author, b.category, b.total, b.available});
        }
        flashStatus("  ●  Catalog Sorted  ", ACCENT_INDIGO);
    }

    private ArrayList<Book> mergeSort(ArrayList<Book> list, int criteria) {
        if (list.size() <= 1) return list;
        int mid = list.size() / 2;
        ArrayList<Book> left = mergeSort(new ArrayList<>(list.subList(0, mid)), criteria);
        ArrayList<Book> right = mergeSort(new ArrayList<>(list.subList(mid, list.size())), criteria);
        return merge(left, right, criteria);
    }

    private ArrayList<Book> merge(ArrayList<Book> left, ArrayList<Book> right, int criteria) {
        ArrayList<Book> merged = new ArrayList<>();
        int i = 0, j = 0;
        while (i < left.size() && j < right.size()) {
            boolean pickLeft = switch (criteria) {
                case 1 -> left.get(i).title.compareToIgnoreCase(right.get(j).title) <= 0;
                case 2 -> left.get(i).available >= right.get(j).available;
                default -> left.get(i).id <= right.get(j).id;
            };
            if (pickLeft) merged.add(left.get(i++));
            else merged.add(right.get(j++));
        }
        while (i < left.size()) merged.add(left.get(i++));
        while (j < right.size()) merged.add(right.get(j++));
        return merged;
    }

    private void animateStat(JLabel label, int from, int to) {
        if (from == to) {
            label.setText(String.valueOf(to));
            return;
        }
        Timer timer = new Timer(18, null);
        final int[] current = {from};
        int step = Math.max(1, Math.abs(to - from) / 12);
        timer.addActionListener(e -> {
            if (current[0] < to) current[0] = Math.min(to, current[0] + step);
            else if (current[0] > to) current[0] = Math.max(to, current[0] - step);
            label.setText(String.valueOf(current[0]));
            if (current[0] == to) timer.stop();
        });
        timer.start();
    }

    private void flashStatus(String message, Color color) {
        statusTicker.setText(message);
        statusTicker.setForeground(color);
        statusTicker.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 35));
        Timer reset = new Timer(3000, e -> {
            statusTicker.setForeground(ACCENT_GREEN);
            statusTicker.setBackground(new Color(16, 185, 129, 30));
        });
        reset.setRepeats(false);
        reset.start();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private String getActiveLoanTitle(Connection c, String memberName) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT b.title FROM loans l JOIN books b ON b.id = l.book_id " +
                        "WHERE LOWER(TRIM(l.borrower)) = LOWER(?) AND l.status = 'ISSUED' LIMIT 1")) {
            ps.setString(1, memberName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }
        }
        return null;
    }

    private String getActiveReservationTitle(Connection c, String memberName) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT b.title FROM reservations r JOIN books b ON b.id = r.book_id " +
                        "WHERE LOWER(TRIM(r.borrower)) = LOWER(?) AND r.status = 'WAITING' LIMIT 1")) {
            ps.setString(1, memberName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }
        }
        return null;
    }

    private void safeRefresh() {
        try {
            searchField.setText("");
            sortCombo.setSelectedIndex(0);
            refreshBooks();
            refreshQueueFromDatabase();
            flashStatus("  ●  Records Synchronized  ", ACCENT_BLUE);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshBooks() throws SQLException {
        inventory.clear();
        model.setRowCount(0);
        try (Connection c = connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM books ORDER BY id")) {
            while (rs.next()) {
                Book b = new Book(rs.getInt("id"), rs.getString("title"), rs.getString("author"),
                        rs.getString("category"), rs.getInt("total_copies"), rs.getInt("available_copies"));
                inventory.add(b);
                model.addRow(new Object[]{b.id, b.title, b.author, b.category, b.total, b.available});
            }
        }
        int total = 0, avail = 0;
        for (Book b : inventory) {
            total += b.total;
            avail += b.available;
        }
        animateStat(totalLabel, displayedTotal, total);
        animateStat(availableLabel, displayedAvail, avail);
        displayedTotal = total;
        displayedAvail = avail;
    }

    private void refreshQueueFromDatabase() throws SQLException {
        reservationQueue.clear();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT r.id, r.book_id, r.borrower, b.title FROM reservations r " +
                             "JOIN books b ON b.id = r.book_id WHERE r.status = 'WAITING' ORDER BY r.id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reservationQueue.offer(new Reservation(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4)));
            }
        }
        int newSize = reservationQueue.size();
        animateStat(queueLabel, displayedQueue, newSize);
        displayedQueue = newSize;
    }

    private void addBook() {
        JTextField title = new JTextField(), author = new JTextField(), category = new JTextField(), copies = new JTextField("1");
        if (form("Add New Book", new String[]{"Title", "Author", "Category", "Total Copies"}, new JTextField[]{title, author, category, copies}))
            try {
                int n = Integer.parseInt(copies.getText().trim());
                if (n < 1) throw new IllegalArgumentException("Copies must be at least 1.");
                try (Connection c = connect();
                     PreparedStatement ps = c.prepareStatement("INSERT INTO books(title,author,category,total_copies,available_copies) VALUES(?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, required(title));
                    ps.setString(2, required(author));
                    ps.setString(3, required(category));
                    ps.setInt(4, n);
                    ps.setInt(5, n);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) undoStack.push(new UndoAction("ADD", keys.getInt(1), null));
                    }
                }
                refreshBooks();
                flashStatus("  ●  New Book Added  ", ACCENT_GREEN);
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
    }

    private void updateBook() {
        Book b = selectedBook();
        if (b == null) return;
        JTextField title = new JTextField(b.title), author = new JTextField(b.author), category = new JTextField(b.category), copies = new JTextField(String.valueOf(b.total));
        if (form("Edit Book #" + b.id, new String[]{"Title", "Author", "Category", "Total Copies"}, new JTextField[]{title, author, category, copies}))
            try {
                int n = Integer.parseInt(copies.getText().trim());
                int issuedCount = b.total - b.available;
                if (n < 1 || n < issuedCount)
                    throw new IllegalArgumentException("Total copies cannot be less than currently issued copies (" + issuedCount + ").");
                try (Connection c = connect();
                     PreparedStatement ps = c.prepareStatement("UPDATE books SET title=?,author=?,category=?,total_copies=?,available_copies=? WHERE id=?")) {
                    ps.setString(1, required(title));
                    ps.setString(2, required(author));
                    ps.setString(3, required(category));
                    ps.setInt(4, n);
                    ps.setInt(5, n - issuedCount);
                    ps.setInt(6, b.id);
                    ps.executeUpdate();
                }
                undoStack.push(new UndoAction("UPDATE", b.id, b));
                refreshBooks();
                flashStatus("  ●  Book Updated  ", ACCENT_BLUE);
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
    }

    private void deleteBook() {
        Book b = selectedBook();
        if (b == null) return;
        if (b.available != b.total) {
            showError("All issued copies must be returned before deleting this book.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete '" + b.title + "'?", "Confirm Deletion", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM books WHERE id=?")) {
            ps.setInt(1, b.id);
            ps.executeUpdate();
            undoStack.push(new UndoAction("DELETE", b.id, b));
            refreshBooks();
            flashStatus("  ●  Book Removed  ", ACCENT_RED);
        } catch (Exception ex) {
            showError("Cannot delete a book that has existing loan or reservation records.");
        }
    }

    private void issueBook() {
        Book b = selectedBook();
        if (b == null) return;
        if (b.available < 1) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "No copies are currently available for '" + b.title + "'.\nWould you like to place a reservation in the waitlist instead?",
                    "Unavailable", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) reserveBook();
            return;
        }
        JTextField borrower = new JTextField();
        if (!form("Issue Book: " + b.title, new String[]{"Member / Student Name"}, new JTextField[]{borrower})) return;
        try (Connection c = connect()) {
            String memberName = required(borrower);

            // Enforce: 1 active book per member
            String alreadyIssuedBook = getActiveLoanTitle(c, memberName);
            if (alreadyIssuedBook != null) {
                showError("Issuance Blocked:\n'" + memberName + "' already has an active book issued ('" + alreadyIssuedBook + "').\nPlease return that book before issuing another.");
                return;
            }

            c.setAutoCommit(false);
            try (PreparedStatement lock = c.prepareStatement("SELECT available_copies FROM books WHERE id=? FOR UPDATE")) {
                lock.setInt(1, b.id);
                try (ResultSet rs = lock.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) < 1)
                        throw new IllegalArgumentException("Book is no longer available.");
                }
            }
            try (PreparedStatement p = c.prepareStatement("INSERT INTO loans(book_id,borrower,status) VALUES(?,?,'ISSUED')", Statement.RETURN_GENERATED_KEYS)) {
                p.setInt(1, b.id);
                p.setString(2, memberName);
                p.executeUpdate();
                try (ResultSet k = p.getGeneratedKeys()) {
                    if (k.next())
                        undoStack.push(new UndoAction("ISSUE", k.getInt(1), new Book(b.id, b.title, b.author, b.category, b.total, b.available)));
                }
            }
            try (PreparedStatement p = c.prepareStatement("UPDATE books SET available_copies=available_copies-1 WHERE id=?")) {
                p.setInt(1, b.id);
                p.executeUpdate();
            }
            c.commit();
            refreshBooks();
            flashStatus("  ●  Issued to " + memberName + "  ", ACCENT_GREEN);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void viewActiveLoans() {
        StringBuilder out = new StringBuilder();
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("SELECT l.id, b.title, l.borrower, l.issue_date FROM loans l JOIN books b ON b.id=l.book_id WHERE l.status='ISSUED' ORDER BY l.id ASC");
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                out.append(String.format("Loan #%d  |  %s  |  Member: %s  |  Issued: %s%n",
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getTimestamp(4)));
            }
            if (out.isEmpty()) out.append("No active loans at the moment.");
            JTextArea area = new JTextArea(out.toString(), 14, 68);
            area.setEditable(false);
            area.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Active Loans", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void returnBook() {
        try (Connection c = connect()) {
            java.util.List<String> activeOptions = new ArrayList<>();
            java.util.List<Integer> loanIds = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT l.id, b.title, l.borrower FROM loans l JOIN books b ON b.id = l.book_id WHERE l.status = 'ISSUED' ORDER BY l.id ASC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    loanIds.add(rs.getInt(1));
                    activeOptions.add("Loan #" + rs.getInt(1) + " — " + rs.getString(2) + " (" + rs.getString(3) + ")");
                }
            }

            if (activeOptions.isEmpty()) {
                JOptionPane.showMessageDialog(this, "There are no active loans to return.", "No Active Loans", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String selected = (String) JOptionPane.showInputDialog(this,
                    "Select an active loan to process return:",
                    "Return Book",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    activeOptions.toArray(),
                    activeOptions.get(0));

            if (selected == null) return;
            int idNum = loanIds.get(activeOptions.indexOf(selected));

            c.setAutoCommit(false);
            int bookId;
            try (PreparedStatement p = c.prepareStatement("SELECT book_id FROM loans WHERE id=? AND status='ISSUED' FOR UPDATE")) {
                p.setInt(1, idNum);
                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Loan record is no longer active.");
                    bookId = rs.getInt(1);
                }
            }

            try (PreparedStatement p = c.prepareStatement("UPDATE loans SET status='RETURNED', return_date=CURRENT_TIMESTAMP WHERE id=?")) {
                p.setInt(1, idNum);
                p.executeUpdate();
            }

            // Find first eligible waiting member who does NOT currently hold another issued book
            Integer nextResId = null;
            String nextBorrower = null;
            String bookTitle = "";
            try (PreparedStatement p = c.prepareStatement(
                    "SELECT r.id, r.borrower, b.title FROM reservations r JOIN books b ON b.id = r.book_id " +
                            "WHERE r.book_id = ? AND r.status = 'WAITING' ORDER BY r.id ASC FOR UPDATE")) {
                p.setInt(1, bookId);
                try (ResultSet rs = p.executeQuery()) {
                    while (rs.next()) {
                        String candidate = rs.getString(2);
                        if (getActiveLoanTitle(c, candidate) == null) {
                            nextResId = rs.getInt(1);
                            nextBorrower = candidate;
                            bookTitle = rs.getString(3);
                            break;
                        }
                    }
                }
            }

            if (nextResId != null) {
                try (PreparedStatement p = c.prepareStatement("UPDATE reservations SET status='FULFILLED' WHERE id=?")) {
                    p.setInt(1, nextResId);
                    p.executeUpdate();
                } catch (SQLException enumFallback) {
                    try (PreparedStatement p2 = c.prepareStatement("DELETE FROM reservations WHERE id=?")) {
                        p2.setInt(1, nextResId);
                        p2.executeUpdate();
                    }
                }

                try (PreparedStatement p = c.prepareStatement("INSERT INTO loans(book_id, borrower, status) VALUES(?, ?, 'ISSUED')")) {
                    p.setInt(1, bookId);
                    p.setString(2, nextBorrower);
                    p.executeUpdate();
                }

                c.commit();
                refreshBooks();
                refreshQueueFromDatabase();
                flashStatus("  ●  Returned & Auto-Assigned to " + nextBorrower + "  ", ACCENT_AMBER);
                JOptionPane.showMessageDialog(this,
                        "Book returned and automatically issued to the next eligible member in the waitlist:\n\n" +
                                "Member: " + nextBorrower + "\nBook: " + bookTitle,
                        "Waitlist Reservation Fulfilled", JOptionPane.INFORMATION_MESSAGE);
            } else {
                try (PreparedStatement p = c.prepareStatement("UPDATE books SET available_copies=available_copies+1 WHERE id=?")) {
                    p.setInt(1, bookId);
                    p.executeUpdate();
                }
                c.commit();
                undoStack.push(new UndoAction("RETURN", idNum, new Book(bookId, "", "", "", 0, 0)));
                refreshBooks();
                refreshQueueFromDatabase();
                flashStatus("  ●  Book Returned to Shelf  ", ACCENT_BLUE);
            }
        } catch (Exception ex) {
            showError("Return failed: " + ex.getMessage());
        }
    }

    private void reserveBook() {
        Book b = selectedBook();
        if (b == null) return;
        if (b.available > 0) {
            JOptionPane.showMessageDialog(this,
                    "'" + b.title + "' has " + b.available + " copies available on the shelf.\nReservations are only required when all copies are checked out.",
                    "Copies Available", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JTextField borrower = new JTextField();
        if (!form("Reserve Book: " + b.title, new String[]{"Member / Student Name"}, new JTextField[]{borrower})) return;

        try (Connection c = connect()) {
            String studentName = required(borrower);

            // Enforce: Member cannot reserve if they already hold an issued book or have an active reservation
            String activeLoanBook = getActiveLoanTitle(c, studentName);
            if (activeLoanBook != null) {
                showError("Reservation Blocked:\n'" + studentName + "' currently has '" + activeLoanBook + "' issued.\nReturn the current book before reserving another.");
                return;
            }

            String activeResBook = getActiveReservationTitle(c, studentName);
            if (activeResBook != null) {
                showError("Reservation Blocked:\n'" + studentName + "' already has an active waitlist reservation for '" + activeResBook + "'.");
                return;
            }

            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO reservations(book_id, borrower, status) VALUES(?, ?, 'WAITING')", Statement.RETURN_GENERATED_KEYS)) {
                p.setInt(1, b.id);
                p.setString(2, studentName);
                p.executeUpdate();
                try (ResultSet k = p.getGeneratedKeys()) {
                    if (k.next()) undoStack.push(new UndoAction("RESERVE", k.getInt(1), null));
                }
            }

            refreshQueueFromDatabase();

            int positionForBook = 0;
            for (Reservation r : reservationQueue) {
                if (r.bookId == b.id) positionForBook++;
            }

            flashStatus("  ●  Reservation Confirmed for " + studentName + "  ", ACCENT_AMBER);
            JOptionPane.showMessageDialog(this,
                    "Reservation confirmed for " + studentName + ".\nQueue position for '" + b.title + "': #" + positionForBook +
                            "\nThe book will be automatically assigned when a copy is returned.",
                    "Waitlist Confirmed", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError("Reservation failed: " + ex.getMessage());
        }
    }

    private void viewWaitlistQueue() {
        try {
            refreshQueueFromDatabase();
            StringBuilder sb = new StringBuilder();
            if (reservationQueue.isEmpty()) {
                sb.append("The waitlist is currently empty.");
            } else {
                int pos = 1;
                for (Reservation r : reservationQueue) {
                    sb.append(String.format("#%d  |  Member: %s  |  Book: %s (ID: %d)%n",
                            pos++, r.borrower, r.bookTitle, r.bookId));
                }
            }
            JTextArea area = new JTextArea(sb.toString(), 12, 62);
            area.setEditable(false);
            area.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Current Waitlist", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void searchBook() {
        String q = searchField.getText().trim();
        if (q.isEmpty()) {
            model.setRowCount(0);
            for (Book b : inventory) {
                model.addRow(new Object[]{b.id, b.title, b.author, b.category, b.total, b.available});
            }
            return;
        }
        try {
            if (q.matches("\\d+")) {
                ArrayList<Book> sorted = new ArrayList<>(inventory);
                sorted.sort(Comparator.comparingInt(x -> x.id));
                int target = Integer.parseInt(q), lo = 0, hi = sorted.size() - 1;
                Book found = null;
                while (lo <= hi) {
                    int mid = (lo + hi) / 2;
                    if (sorted.get(mid).id == target) {
                        found = sorted.get(mid);
                        break;
                    }
                    if (sorted.get(mid).id < target) lo = mid + 1;
                    else hi = mid - 1;
                }
                model.setRowCount(0);
                if (found != null) {
                    model.addRow(new Object[]{found.id, found.title, found.author, found.category, found.total, found.available});
                    flashStatus("  ●  Book ID #" + target + " Located  ", ACCENT_BLUE);
                } else {
                    flashStatus("  ●  No Book Found for ID #" + target + "  ", ACCENT_AMBER);
                }
            } else {
                model.setRowCount(0);
                int count = 0;
                for (Book b : inventory) {
                    if (b.title.toLowerCase().contains(q.toLowerCase()) ||
                            b.author.toLowerCase().contains(q.toLowerCase()) ||
                            b.category.toLowerCase().contains(q.toLowerCase())) {
                        model.addRow(new Object[]{b.id, b.title, b.author, b.category, b.total, b.available});
                        count++;
                    }
                }
                flashStatus("  ●  " + count + " Matching Record(s)  ", ACCENT_BLUE);
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void undoLast() {
        if (undoStack.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No recent actions available to undo.");
            return;
        }
        UndoAction a = undoStack.peek();
        int confirm = JOptionPane.showConfirmDialog(this, "Revert last action (" + a.type + ")?", "Confirm Undo", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try (Connection c = connect()) {
            switch (a.type) {
                case "ADD" -> {
                    try (PreparedStatement p = c.prepareStatement("DELETE FROM books WHERE id=? AND NOT EXISTS(SELECT 1 FROM loans WHERE book_id=?) AND NOT EXISTS(SELECT 1 FROM reservations WHERE book_id=?)")) {
                        p.setInt(1, a.id);
                        p.setInt(2, a.id);
                        p.setInt(3, a.id);
                        if (p.executeUpdate() == 0)
                            throw new IllegalArgumentException("Cannot revert: book already has loan or reservation activity.");
                    }
                }
                case "DELETE" -> {
                    Book b = a.book;
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO books(id,title,author,category,total_copies,available_copies) VALUES(?,?,?,?,?,?)")) {
                        p.setInt(1, b.id);
                        p.setString(2, b.title);
                        p.setString(3, b.author);
                        p.setString(4, b.category);
                        p.setInt(5, b.total);
                        p.setInt(6, b.available);
                        p.executeUpdate();
                    }
                }
                case "UPDATE" -> {
                    Book b = a.book;
                    try (PreparedStatement p = c.prepareStatement("UPDATE books SET title=?,author=?,category=?,total_copies=?,available_copies=? WHERE id=?")) {
                        p.setString(1, b.title);
                        p.setString(2, b.author);
                        p.setString(3, b.category);
                        p.setInt(4, b.total);
                        p.setInt(5, b.available);
                        p.setInt(6, b.id);
                        p.executeUpdate();
                    }
                }
                case "ISSUE" -> {
                    try (PreparedStatement p = c.prepareStatement("DELETE FROM loans WHERE id=? AND status='ISSUED'")) {
                        p.setInt(1, a.id);
                        if (p.executeUpdate() == 0)
                            throw new IllegalArgumentException("Cannot revert: loan is no longer active.");
                    }
                    try (PreparedStatement p = c.prepareStatement("UPDATE books SET available_copies=available_copies+1 WHERE id=?")) {
                        p.setInt(1, a.book.id);
                        p.executeUpdate();
                    }
                }
                case "RETURN" -> {
                    try (PreparedStatement p = c.prepareStatement("UPDATE loans SET status='ISSUED',return_date=NULL WHERE id=? AND status='RETURNED'")) {
                        p.setInt(1, a.id);
                        if (p.executeUpdate() == 0) throw new IllegalArgumentException("Cannot revert return.");
                    }
                    try (PreparedStatement p = c.prepareStatement("UPDATE books SET available_copies=available_copies-1 WHERE id=?")) {
                        p.setInt(1, a.book.id);
                        p.executeUpdate();
                    }
                }
                case "RESERVE" -> {
                    try (PreparedStatement p = c.prepareStatement("UPDATE reservations SET status='CANCELLED' WHERE id=? AND status='WAITING'")) {
                        p.setInt(1, a.id);
                        p.executeUpdate();
                    }
                }
            }
            undoStack.pop();
            refreshBooks();
            refreshQueueFromDatabase();
            flashStatus("  ●  Last Action Reverted  ", ACCENT_INDIGO);
        } catch (Exception ex) {
            showError("Undo failed: " + ex.getMessage());
        }
    }

    private Book selectedBook() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a book from the catalog first.");
            return null;
        }
        int id = (int) model.getValueAt(row, 0);
        for (Book b : inventory) if (b.id == id) return b;
        return null;
    }

    private boolean form(String title, String[] labels, JTextField[] fields) {
        JPanel p = new JPanel(new GridLayout(labels.length, 2, 10, 10));
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
            p.add(fields[i]);
        }
        SwingUtilities.invokeLater(fields[0]::requestFocusInWindow);
        return JOptionPane.showConfirmDialog(this, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private String required(JTextField f) {
        String s = f.getText().trim();
        if (s.isEmpty()) throw new IllegalArgumentException("All fields are required.");
        return s;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Notice", JOptionPane.ERROR_MESSAGE);
    }

    private static class Book {
        int id, total, available;
        String title, author, category;
        Book(int i, String t, String a, String c, int n, int av) {
            id = i; title = t; author = a; category = c; total = n; available = av;
        }
    }

    private static class Reservation {
        int id, bookId;
        String borrower, bookTitle;
        Reservation(int i, int b, String n, String t) {
            id = i; bookId = b; borrower = n; bookTitle = t;
        }
    }

    private static class UndoAction {
        String type;
        int id;
        Book book;
        UndoAction(String t, int i, Book b) {
            type = t; id = i; book = b;
        }
    }

    public static void main(String[] args) {
        try {
            FlatDarkLaf.setup();
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("TitlePane.background", new Color(15, 23, 42));
            UIManager.put("TitlePane.foreground", Color.WHITE);
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            String[] options = {"Administrator Sign In", "Reader / Member Access"};
            int choice = JOptionPane.showOptionDialog(null,
                    "Welcome to Smart Library Management System\nPlease select your access mode:",
                    "System Sign In",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[0]);

            if (choice == JOptionPane.CLOSED_OPTION) System.exit(0);

            boolean startAsAdmin = false;
            if (choice == 0) {
                if (!promptAdminLogin(null)) {
                    System.exit(0);
                }
                startAsAdmin = true;
            }

            LibraryApp app = new LibraryApp(startAsAdmin);
            Point target = app.getLocation();
            int offset = 36;
            app.setLocation(target.x, target.y + offset);
            app.setVisible(true);

            final int[] remaining = {offset};
            Timer slideTimer = new Timer(12, e -> {
                if (remaining[0] <= 0) {
                    app.setLocation(target);
                    ((Timer) e.getSource()).stop();
                } else {
                    int step = Math.max(1, remaining[0] / 4);
                    remaining[0] -= step;
                    app.setLocation(target.x, target.y + remaining[0]);
                }
            });
            slideTimer.start();
        });
    }
}