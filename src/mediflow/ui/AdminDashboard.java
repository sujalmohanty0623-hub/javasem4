package mediflow.ui;
import mediflow.db.DBConnection;
import mediflow.util.Session;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class AdminDashboard extends Frame {
    private CardLayout cardLayout;
    private Panel contentPanel;

    private final Color SIDEBAR_COLOR = new Color(44, 62, 80);
    private final Color NAV_BTN_COLOR = new Color(52, 73, 94);
    private final Color ACCENT_COLOR = new Color(192, 57, 43); // Admin Red

    public AdminDashboard() {
        setTitle("MediFlow | Admin Control - " + Session.name);
        setSize(1200, 800);
        setLayout(new BorderLayout());
        setBackground(new Color(236, 240, 241));

        // --- SIDEBAR ---
        Panel sidebar = new Panel(new GridBagLayout());
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setPreferredSize(new Dimension(240, 800));
        
        GridBagConstraints sgbc = new GridBagConstraints();
        sgbc.fill = GridBagConstraints.HORIZONTAL;
        sgbc.gridx = 0; sgbc.insets = new Insets(2, 8, 2, 8);

        Label brand = new Label("ADMIN PANEL", Label.CENTER);
        brand.setFont(new Font("SansSerif", Font.BOLD, 22));
        brand.setForeground(Color.WHITE);
        sgbc.gridy = 0; sgbc.insets = new Insets(20, 5, 30, 5);
        sidebar.add(brand, sgbc);

        String[] navs = {"Statistics", "Manage Doctors", "Staff Records", "Notices", "Logout"};
        int row = 1;
        for (String nav : navs) {
            Button btn = new Button(nav);
            btn.setBackground(NAV_BTN_COLOR);
            btn.setForeground(Color.WHITE);
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            btn.setPreferredSize(new Dimension(220, 45));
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

        // --- CONTENT ---
        cardLayout = new CardLayout();
        contentPanel = new Panel(cardLayout);
        contentPanel.setBackground(Color.WHITE);

        contentPanel.add(createStatsPanel(), "Statistics");
        contentPanel.add(createDoctorPanel(), "Manage Doctors");
        contentPanel.add(createStaffPanel(), "Staff Records");
        contentPanel.add(createNoticePanel(), "Notices");

        add(contentPanel, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.exit(0); }
        });
        
        refreshPanel("Statistics");
        setLocationRelativeTo(null);
    }

    private void updateBtnColors(Button active, Panel sidebar) {
        for (Component c : sidebar.getComponents()) {
            if (c instanceof Button) c.setBackground(NAV_BTN_COLOR);
        }
        active.setBackground(ACCENT_COLOR);
    }

    private void refreshPanel(String name) {
        if (name.equals("Statistics")) loadStats();
    }

    private Label s1, s2;
    private Panel createStatsPanel() {
        Panel p = new Panel(new GridLayout(2, 2, 20, 20));
        p.setBackground(Color.WHITE);
        s1 = new Label("Total Patients: Loading..."); s1.setFont(new Font("SansSerif", Font.BOLD, 20));
        s2 = new Label("Appointments Today: Loading..."); s2.setFont(new Font("SansSerif", Font.BOLD, 20));
        p.add(s1); p.add(s2);
        return p;
    }

    private void loadStats() {
        try (Connection c = DBConnection.getConnection()) {
            ResultSet rs1 = c.createStatement().executeQuery("SELECT COUNT(*) FROM patients");
            if(rs1.next()) s1.setText("Total Patients: " + rs1.getInt(1));
            ResultSet rs2 = c.createStatement().executeQuery("SELECT COUNT(*) FROM tokens WHERE token_date=DATE_FORMAT(NOW(), '%d/%m/%Y')");
            if(rs2.next()) s2.setText("Appointments Today: " + rs2.getInt(1));
        } catch (SQLException e) {}
    }

    private TextField dName, dDept;
    private Panel createDoctorPanel() {
        Panel p = new Panel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints(); g.insets = new Insets(10,10,10,10);
        g.gridx=0; g.gridy=0; p.add(new Label("Doctor Name:"), g);
        g.gridx=1; dName = new TextField(20); p.add(dName, g);
        g.gridx=0; g.gridy=1; p.add(new Label("Department:"), g);
        g.gridx=1; dDept = new TextField(15); p.add(dDept, g);
        g.gridy=2; Button b = new Button("ADD DOCTOR");
        b.setBackground(new Color(39, 174, 96)); b.setForeground(Color.WHITE);
        b.addActionListener(e -> {
            if (dName.getText().isEmpty() || dDept.getText().isEmpty()) return;
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps = c.prepareStatement("INSERT INTO doctors (full_name, department) VALUES (?,?)");
                ps.setString(1, dName.getText()); ps.setString(2, dDept.getText());
                ps.executeUpdate();
                new MessageDialog(this, "Success", "Doctor added to system.").setVisible(true);
            } catch (SQLException ex) {}
        });
        p.add(b, g);
        return p;
    }

    private Panel createStaffPanel() { 
        Panel p = new Panel(new BorderLayout()); 
        p.add(new Label("Staff Payroll & Management... Coming Soon", Label.CENTER), BorderLayout.CENTER);
        return p; 
    }

    private TextArea nArea;
    private Panel createNoticePanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        nArea = new TextArea();
        p.add(new Label("Update Hospital Notice Board:"), BorderLayout.NORTH);
        p.add(nArea, BorderLayout.CENTER);
        Button b = new Button("PUBLISH NOTICE");
        b.setBackground(ACCENT_COLOR); b.setForeground(Color.WHITE);
        b.addActionListener(e -> {
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps = c.prepareStatement("INSERT INTO notices (content) VALUES (?)");
                ps.setString(1, nArea.getText());
                ps.executeUpdate();
                new MessageDialog(this, "Published", "Notice is now live on Landing Screen.").setVisible(true);
            } catch (SQLException ex) {}
        });
        p.add(b, BorderLayout.SOUTH);
        return p;
    }
}
