package mediflow.ui;
import mediflow.db.DBConnection;
import mediflow.util.Session;
import mediflow.service.QueueService;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DoctorDashboard extends Frame {
    private CardLayout cardLayout;
    private Panel contentPanel;
    private DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Color SIDEBAR_COLOR = new Color(41, 128, 185);
    private final Color NAV_BTN_COLOR = new Color(52, 152, 219);
    private final Color ACCENT_COLOR = new Color(44, 62, 80);

    public DoctorDashboard() {
        setTitle("MediFlow | Doctor's Portal - Dr. " + Session.name);
        setSize(1200, 800);
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));

        // --- SIDEBAR ---
        Panel sidebar = new Panel(new GridBagLayout());
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setPreferredSize(new Dimension(240, 800));
        
        GridBagConstraints sgbc = new GridBagConstraints();
        sgbc.fill = GridBagConstraints.HORIZONTAL;
        sgbc.gridx = 0; sgbc.insets = new Insets(2, 8, 2, 8);

        Label brand = new Label("DOCTOR LOUNGE", Label.CENTER);
        brand.setFont(new Font("SansSerif", Font.BOLD, 20));
        brand.setForeground(Color.WHITE);
        sgbc.gridy = 0; sgbc.insets = new Insets(20, 5, 30, 5);
        sidebar.add(brand, sgbc);

        String[] navs = {"Queue Monitor", "Consultation", "Patient History", "Online Queries", "Logout"};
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

        // --- CONTENT AREA ---
        cardLayout = new CardLayout();
        contentPanel = new Panel(cardLayout);
        contentPanel.setBackground(Color.WHITE);
        
        contentPanel.add(createQueuePanel(), "Queue Monitor");
        contentPanel.add(createConsultPanel(), "Consultation");
        contentPanel.add(createHistoryPanel(), "Patient History");
        contentPanel.add(createQueriesPanel(), "Online Queries");

        add(contentPanel, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.exit(0); }
        });
        
        refreshPanel("Queue Monitor");
        setLocationRelativeTo(null);
    }

    private void updateBtnColors(Button active, Panel sidebar) {
        for (Component c : sidebar.getComponents()) {
            if (c instanceof Button) c.setBackground(NAV_BTN_COLOR);
        }
        active.setBackground(ACCENT_COLOR);
    }

    private void refreshPanel(String name) {
        if (name.equals("Queue Monitor")) {
            loadQueue();
            loadHistory(recentHistoryArea, "", 8);
        }
        else if (name.equals("Patient History")) {
            loadHistory(historyArea, "", 0);
        }
        else if (name.equals("Online Queries")) loadQueries();
    }

    private TextArea queueArea, recentHistoryArea, historyArea;
    private TextField tknToAct;
    private Panel createQueuePanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        p.setBackground(Color.WHITE);
        
        Label l = new Label("  DOCTOR'S OVERVIEW - " + LocalDate.now().format(dtf), Label.LEFT);
        l.setFont(new Font("SansSerif", Font.BOLD, 18));
        l.setForeground(ACCENT_COLOR);
        p.add(l, BorderLayout.NORTH);
        
        Panel mainSplit = new Panel(new GridLayout(2, 1, 0, 15));
        
        // Queue Section
        Panel qSection = new Panel(new BorderLayout(5, 5));
        Label qLbl = new Label("📋 LIVE PATIENT QUEUE", Label.LEFT);
        qLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        qSection.add(qLbl, BorderLayout.NORTH);
        queueArea = new TextArea(); queueArea.setEditable(false);
        queueArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        qSection.add(queueArea, BorderLayout.CENTER);
        mainSplit.add(qSection);

        // Recent History Section
        Panel hSection = new Panel(new BorderLayout(5, 5));
        Label hLbl = new Label("🕒 RECENT CONSULTATIONS", Label.LEFT);
        hLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        hSection.add(hLbl, BorderLayout.NORTH);
        recentHistoryArea = new TextArea(); recentHistoryArea.setEditable(false);
        recentHistoryArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        hSection.add(recentHistoryArea, BorderLayout.CENTER);
        mainSplit.add(hSection);

        p.add(mainSplit, BorderLayout.CENTER);
        
        Panel bot = new Panel(new FlowLayout(FlowLayout.RIGHT));
        bot.add(new Label("Active Token #:")); tknToAct = new TextField(5); bot.add(tknToAct);
        
        Button call = createActionButton("CALL PATIENT", new Color(39, 174, 96));
        call.addActionListener(e -> updateStatus("IN_PROGRESS"));
        
        Button done = createActionButton("MARK CONSULTED", SIDEBAR_COLOR);
        done.addActionListener(e -> updateStatus("CONSULTED"));
        
        bot.add(call); bot.add(done);
        p.add(bot, BorderLayout.SOUTH);
        return p;
    }

    private Button createActionButton(String text, Color bg) {
        Button b = new Button(text);
        b.setBackground(bg); b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setPreferredSize(new Dimension(140, 35));
        return b;
    }

    private void loadQueue() {
        try {
            queueArea.setText(QueueService.getQueueDisplay(Session.entityId, LocalDate.now().format(dtf)));
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void updateStatus(String s) {
        String tValue = tknToAct.getText().trim();
        if (tValue.isEmpty()) return;
        
        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps = c.prepareStatement("UPDATE tokens SET status=? WHERE doctor_id=? AND token_number=? AND token_date=?");
            ps.setString(1, s); ps.setInt(2, Session.entityId);
            ps.setInt(3, Integer.parseInt(tValue));
            ps.setString(4, LocalDate.now().format(dtf));
            ps.executeUpdate();
            loadQueue();
            if (s.equals("CONSULTED")) {
                cardLayout.show(contentPanel, "Consultation");
            }
        } catch (Exception e) {}
    }

    private TextField symp, diag, follow;
    private TextArea notes;
    private Panel createConsultPanel() {
        Panel p = new Panel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10,15,10,15); g.fill = GridBagConstraints.HORIZONTAL;
        
        Label h = new Label("Consultation Diagnosis Entry", Label.CENTER);
        h.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.gridwidth = 2; g.gridx = 0; g.gridy = 0; p.add(h, g);
        g.gridwidth = 1;

        g.gridx=0; g.gridy=1; p.add(new Label("Chief Symptoms:"), g);
        g.gridx=1; symp = new TextField(35); p.add(symp, g);
        
        g.gridx=0; g.gridy=2; p.add(new Label("Final Diagnosis:"), g);
        g.gridx=1; diag = new TextField(35); p.add(diag, g);
        
        g.gridx=0; g.gridy=3; p.add(new Label("Observation Notes:"), g);
        g.gridx=1; notes = new TextArea("", 5, 35); p.add(notes, g);
        
        g.gridx=0; g.gridy=4; p.add(new Label("Follow-up (Date):"), g);
        g.gridx=1; follow = new TextField(15); p.add(follow, g);
        
        g.gridy=5; gbc_fill(g);
        Button save = new Button("SAVE MEDICAL RECORD");
        save.setBackground(new Color(39, 174, 96)); save.setForeground(Color.WHITE);
        save.setFont(new Font("SansSerif", Font.BOLD, 14));
        save.addActionListener(e -> {
            if (diag.getText().isEmpty()) {
                new MessageDialog(this, "Validation", "Diagnosis cannot be empty.").setVisible(true);
                return;
            }
            try (Connection c = DBConnection.getConnection()) {
                PreparedStatement ps1 = c.prepareStatement("SELECT patient_id, appt_id FROM tokens WHERE doctor_id=? AND token_number=? AND token_date=?");
                ps1.setInt(1, Session.entityId); ps1.setInt(2, Integer.parseInt(tknToAct.getText()));
                ps1.setString(3, LocalDate.now().format(dtf));
                ResultSet rs = ps1.executeQuery();
                if (rs.next()) {
                    PreparedStatement ps2 = c.prepareStatement("INSERT INTO consultations (patient_id, doctor_id, appt_id, consult_date, symptoms, diagnosis, notes, follow_up) VALUES (?,?,?,?,?,?,?,?)");
                    ps2.setInt(1, rs.getInt(1)); ps2.setInt(2, Session.entityId); ps2.setInt(3, rs.getInt(2));
                    ps2.setString(4, LocalDate.now().format(dtf));
                    ps2.setString(5, symp.getText()); ps2.setString(6, diag.getText());
                    ps2.setString(7, notes.getText()); ps2.setString(8, follow.getText());
                    ps2.executeUpdate();
                    new MessageDialog(this, "Success", "Patient Record Saved.").setVisible(true);
                }
            } catch (SQLException ex) { ex.printStackTrace(); }
        });
        p.add(save, g);
        return p;
    }

    private void gbc_fill(GridBagConstraints g) { g.gridx=1; g.fill=GridBagConstraints.NONE; g.anchor=GridBagConstraints.EAST; }

    private Panel createHistoryPanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        p.setBackground(Color.WHITE);
        
        Panel top = new Panel(new BorderLayout());
        Label title = new Label("  COMPLETE PATIENT CONSULTATION HISTORY", Label.LEFT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(ACCENT_COLOR);
        top.add(title, BorderLayout.NORTH);

        Panel searchBar = new Panel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new Label("Filter by Name/Phone:"));
        TextField s = new TextField(20); searchBar.add(s);
        Button b = new Button("Search"); searchBar.add(b);
        top.add(searchBar, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        historyArea = new TextArea(); historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p.add(historyArea, BorderLayout.CENTER);
        
        b.addActionListener(e -> loadHistory(historyArea, s.getText(), 0));
        return p;
    }

    private void loadHistory(TextArea area, String filter, int limit) {
        try (Connection c = DBConnection.getConnection()) {
            StringBuilder sql = new StringBuilder(
                "SELECT c.consult_date, p.full_name, c.diagnosis, c.symptoms " +
                "FROM consultations c " +
                "JOIN patients p ON c.patient_id = p.patient_id " +
                "WHERE c.doctor_id = ? "
            );
            if (filter != null && !filter.isEmpty()) {
                sql.append("AND (p.full_name LIKE ? OR p.phone = ?) ");
            }
            sql.append("ORDER BY c.consult_id DESC ");
            if (limit > 0) sql.append("LIMIT ").append(limit);

            PreparedStatement ps = c.prepareStatement(sql.toString());
            ps.setInt(1, Session.entityId);
            if (filter != null && !filter.isEmpty()) {
                ps.setString(2, "%" + filter + "%");
                ps.setString(3, filter);
            }

            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(" %-12s | %-25s | %-25s | %s\n", "Date", "Patient Name", "Diagnosis", "Symptoms"));
            sb.append(" ------------------------------------------------------------------------------------------\n");
            while (rs.next()) {
                sb.append(String.format(" %-12s | %-25s | %-25s | %s\n",
                    rs.getString("consult_date"),
                    rs.getString("full_name"),
                    rs.getString("diagnosis"),
                    rs.getString("symptoms")
                ));
            }
            area.setText(sb.toString());
        } catch (SQLException e) {
            area.setText("Error loading history.");
        }
    }

    private TextArea qList;
    private Panel createQueriesPanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        p.setBackground(Color.WHITE);
        qList = new TextArea(); qList.setEditable(false);
        qList.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p.add(new Label("  Patient Online Queries", Label.LEFT), BorderLayout.NORTH);
        p.add(qList, BorderLayout.CENTER);
        Button r = new Button("Refresh Inbound Queries");
        r.addActionListener(e -> loadQueries());
        p.add(r, BorderLayout.SOUTH);
        return p;
    }
    
    private void loadQueries() {
        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps = c.prepareStatement("SELECT q.query_id, p.full_name, q.subject, q.status FROM online_queries q JOIN patients p ON q.patient_id=p.patient_id WHERE q.doctor_id=?");
            ps.setInt(1, Session.entityId);
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder(" ID | Patient Name         | Subject              | Status\n ----------------------------------------------------------\n");
            while(rs.next()) sb.append(String.format(" %-2d | %-20s | %-20s | %-10s\n", rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            qList.setText(sb.toString());
        } catch (SQLException e) {}
    }
}
