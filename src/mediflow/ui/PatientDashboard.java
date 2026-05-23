package mediflow.ui;
import mediflow.db.DBConnection;
import mediflow.util.Session;
import mediflow.service.QueueService;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class PatientDashboard extends Frame {
    private CardLayout cardLayout;
    private Panel contentPanel;
    private DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Color SIDEBAR_COLOR = new Color(44, 62, 80);
    private final Color NAV_BTN_COLOR = new Color(52, 73, 94);
    private final Color ACCENT_COLOR = new Color(52, 152, 219);

    public PatientDashboard() {
        setTitle("MediFlow | Patient Portal - " + Session.name);
        setSize(1200, 800);
        setLayout(new BorderLayout());
        setBackground(new Color(236, 240, 241));

        // --- SIDEBAR ---
        Panel sidebar = new Panel(new GridBagLayout());
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setPreferredSize(new Dimension(220, 800));
        
        GridBagConstraints sgbc = new GridBagConstraints();
        sgbc.fill = GridBagConstraints.HORIZONTAL;
        sgbc.gridx = 0; sgbc.insets = new Insets(2, 5, 2, 5);

        Label brand = new Label("MEDIFLOW", Label.CENTER);
        brand.setFont(new Font("SansSerif", Font.BOLD, 22));
        brand.setForeground(Color.WHITE);
        sgbc.gridy = 0; sgbc.insets = new Insets(20, 5, 30, 5);
        sidebar.add(brand, sgbc);
        sgbc.insets = new Insets(2, 5, 2, 5);

        String[] navs = {"Home", "Book Appointment", "My Tokens", "History", "Billing", "Logout"};
        int row = 1;
        for (String nav : navs) {
            Button btn = new Button(nav);
            btn.setBackground(NAV_BTN_COLOR);
            btn.setForeground(Color.WHITE);
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            btn.setPreferredSize(new Dimension(200, 45));
            btn.addActionListener(e -> {
                if (nav.equals("Logout")) {
                    Session.clear(); dispose(); new LandingFrame().setVisible(true);
                } else {
                    cardLayout.show(contentPanel, nav);
                    refreshPanel(nav);
                    updateBtnColors(btn, sidebar);
                }
            });
            sgbc.gridy = row++;
            sidebar.add(btn, sgbc);
        }
        add(sidebar, BorderLayout.WEST);

        // --- CONTENT AREA ---
        cardLayout = new CardLayout();
        contentPanel = new Panel(cardLayout);
        contentPanel.setBackground(Color.WHITE);
        
        contentPanel.add(createHomePanel(), "Home");
        contentPanel.add(createBookingPanel(), "Book Appointment");
        contentPanel.add(createTokenViewPanel(), "My Tokens");
        contentPanel.add(createHistoryPanel(), "History");
        contentPanel.add(createBillingPanel(), "Billing");

        add(contentPanel, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.exit(0); }
        });
        
        refreshPanel("Home");
        setLocationRelativeTo(null);
    }

    private void updateBtnColors(Button active, Panel sidebar) {
        for (Component c : sidebar.getComponents()) {
            if (c instanceof Button) {
                c.setBackground(NAV_BTN_COLOR);
            }
        }
        active.setBackground(ACCENT_COLOR);
    }

    private void refreshPanel(String name) {
        if (name.equals("Home")) loadSummary();
    }

    // --- SUB-PANELS ---

    private Label welcome, activeToken;
    private Panel createHomePanel() {
        Panel p = new Panel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        
        welcome = new Label("Welcome, " + Session.name, Label.CENTER);
        welcome.setFont(new Font("SansSerif", Font.BOLD, 28));
        welcome.setForeground(SIDEBAR_COLOR);
        gbc.gridx = 0; gbc.gridy = 0; gbc.insets = new Insets(10,10,30,10);
        p.add(welcome, gbc);

        activeToken = new Label("No active tokens today.", Label.CENTER);
        activeToken.setFont(new Font("SansSerif", Font.ITALIC, 18));
        activeToken.setForeground(ACCENT_COLOR);
        gbc.gridy = 1;
        p.add(activeToken, gbc);

        return p;
    }

    private void loadSummary() {
        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps = c.prepareStatement("SELECT token_number FROM tokens WHERE patient_id=? AND token_date=? AND status!='DONE' LIMIT 1");
            ps.setInt(1, Session.entityId);
            ps.setString(2, LocalDate.now().format(dtf));
            ResultSet rs = ps.executeQuery();
            if(rs.next()) activeToken.setText("ACTIVE TOKEN FOR TODAY: #" + String.format("%02d", rs.getInt(1)));
            else activeToken.setText("No active token found for today.");
        } catch (SQLException e) {}
    }

    private Choice docC;
    private Panel createBookingPanel() {
        Panel p = new Panel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10,10,10,10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Label l = new Label("Book New OPD Appointment", Label.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 20));
        gbc.gridwidth = 2; gbc.gridx = 0; gbc.gridy = 0; p.add(l, gbc);
        gbc.gridwidth = 1;

        gbc.gridx = 0; gbc.gridy = 1; p.add(new Label("Select Doctor/Specialist:"), gbc);
        gbc.gridx = 1; docC = new Choice();
        try (Connection c = DBConnection.getConnection()) {
            ResultSet rs = c.createStatement().executeQuery("SELECT doctor_id, full_name, department FROM doctors WHERE is_available=TRUE");
            while(rs.next()) docC.add(rs.getString(2) + " ("+rs.getString(3)+") [ID:"+rs.getInt(1)+"]");
        } catch (SQLException e) {}
        p.add(docC, gbc);
        
        gbc.gridx = 1; gbc.gridy = 2; 
        Button b = new Button("GENERATE TOKEN");
        b.setBackground(new Color(39, 174, 96)); b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                String dStr = docC.getSelectedItem();
                if (dStr == null) return;
                int dId = Integer.parseInt(dStr.substring(dStr.lastIndexOf(":")+1, dStr.length()-1));
                String date = LocalDate.now().format(dtf);
                int tNo = QueueService.getNextTokenNumber(dId, date, "NORMAL");
                
                PreparedStatement ps = c.prepareStatement("INSERT INTO tokens (patient_id, doctor_id, token_number, token_date) VALUES (?,?,?,?)");
                ps.setInt(1, Session.entityId); ps.setInt(2, dId); ps.setInt(3, tNo); ps.setString(4, date);
                ps.executeUpdate();
                
                new MessageDialog(this, "Booked", "Appointment Confirmed!\nYour Token Number is: " + tNo).setVisible(true);
                loadSummary();
            } catch (SQLException ex) { ex.printStackTrace(); }
        });
        p.add(b, gbc);
        return p;
    }

    private TextArea tArea;
    private Panel createTokenViewPanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        p.setBackground(Color.WHITE);
        Label header = new Label("  My Token Activity", Label.LEFT);
        header.setFont(new Font("SansSerif", Font.BOLD, 18));
        p.add(header, BorderLayout.NORTH);

        tArea = new TextArea(); tArea.setEditable(false);
        tArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p.add(tArea, BorderLayout.CENTER);

        Button r = new Button("Refresh My Status");
        r.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps = c.prepareStatement("SELECT token_date, token_number, status FROM tokens WHERE patient_id=? ORDER BY token_id DESC");
                ps.setInt(1, Session.entityId);
                ResultSet rs = ps.executeQuery();
                StringBuilder sb = new StringBuilder(String.format(" %-12s | %-8s | %-12s\n", "DATE", "TOKEN #", "STATUS"));
                sb.append(" ----------------------------------------\n");
                while(rs.next()) sb.append(String.format(" %-12s | %-8d | %-12s\n", rs.getString(1), rs.getInt(2), rs.getString(3)));
                tArea.setText(sb.toString());
            } catch (SQLException ex) {}
        });
        p.add(r, BorderLayout.SOUTH);
        return p;
    }

    private Panel createHistoryPanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        TextArea h = new TextArea(); h.setEditable(false);
        h.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p.add(new Label("  Medical Consultation History", Label.LEFT), BorderLayout.NORTH);
        p.add(h, BorderLayout.CENTER);
        Button l = new Button("Reload Records");
        l.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps = c.prepareStatement("SELECT consult_date, diagnosis, symptoms FROM consultations WHERE patient_id=? ORDER BY consult_id DESC");
                ps.setInt(1, Session.entityId);
                ResultSet rs = ps.executeQuery();
                StringBuilder sb = new StringBuilder(" Date       | Diagnosis\n --------------------------------\n");
                while(rs.next()) sb.append(String.format(" %-10s | %s\n", rs.getString(1), rs.getString(2)));
                h.setText(sb.toString());
            } catch (SQLException ex) {}
        });
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    private Panel createBillingPanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        TextArea b = new TextArea(); b.setEditable(false);
        b.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p.add(new Label("  Outstanding Dues & Invoices", Label.LEFT), BorderLayout.NORTH);
        p.add(b, BorderLayout.CENTER);
        Button l = new Button("Check Billing Status");
        l.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps = c.prepareStatement("SELECT total_amount, balance_due, payment_status FROM billing WHERE patient_id=?");
                ps.setInt(1, Session.entityId);
                ResultSet rs = ps.executeQuery();
                StringBuilder sb = new StringBuilder(" Bill Amt | Due Amt | Status\n ---------------------------\n");
                while(rs.next()) sb.append(String.format(" ₹%-8.2f | ₹%-7.2f | %-10s\n", rs.getDouble(1), rs.getDouble(2), rs.getString(3)));
                b.setText(sb.toString());
            } catch (SQLException ex) {}
        });
        p.add(l, BorderLayout.SOUTH);
        return p;
    }
}
