package mediflow.ui;
import mediflow.db.DBConnection;
import mediflow.util.Session;
import mediflow.service.QueueService;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ReceptionistDashboard extends Frame {
    private CardLayout cardLayout;
    private Panel contentPanel;
    private DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Color SIDEBAR_COLOR = new Color(22, 160, 133); // Teal
    private final Color NAV_BTN_COLOR = new Color(26, 188, 156);
    private final Color ACCENT_COLOR = new Color(44, 62, 80);

    public ReceptionistDashboard() {
        setTitle("MediFlow | Front Desk - " + Session.name);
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

        Label brand = new Label("RECEPTION", Label.CENTER);
        brand.setFont(new Font("SansSerif", Font.BOLD, 22));
        brand.setForeground(Color.WHITE);
        sgbc.gridy = 0; sgbc.insets = new Insets(20, 5, 30, 5);
        sidebar.add(brand, sgbc);

        String[] navs = {"Queue Monitor", "New Patient", "Token Issuance", "Billing", "Logout"};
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
        
        contentPanel.add(createQueuePanel(), "Queue Monitor");
        contentPanel.add(new RegisterDialog(this).getComponent(false), "New Patient");
        contentPanel.add(createTokenPanel(), "Token Issuance");
        contentPanel.add(createBillingPanel(), "Billing");

        add(contentPanel, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.exit(0); }
        });
        
        refreshPanel("Queue Monitor");
        setLocationRelativeTo(null);
    }

    private void refreshPanel(String name) {
        if (name.equals("Queue Monitor")) syncQueues();
    }

    private void updateBtnColors(Button active, Panel sidebar) {
        for (Component c : sidebar.getComponents()) {
            if (c instanceof Button) c.setBackground(NAV_BTN_COLOR);
        }
        active.setBackground(ACCENT_COLOR);
    }

    private TextArea activeQueuesArea, consultedArea, contactResultArea;
    private TextField contactSearchField;

    private Panel createQueuePanel() {
        Panel p = new Panel(new BorderLayout(15, 15));
        p.setBackground(Color.WHITE);
        
        Label h = new Label("  HOSPITAL REAL-TIME QUEUE MONITOR", Label.LEFT);
        h.setFont(new Font("SansSerif", Font.BOLD, 18));
        h.setForeground(ACCENT_COLOR);
        p.add(h, BorderLayout.NORTH);

        Panel mainContent = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(5, 5, 5, 5);

        // 1. Active Queues
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 1.0; gbc.weighty = 0.5;
        Panel activePanel = new Panel(new BorderLayout());
        activePanel.add(new Label("📋 ACTIVE DOCTOR QUEUES (Waiting/In-Progress)"), BorderLayout.NORTH);
        activeQueuesArea = new TextArea(); activeQueuesArea.setEditable(false);
        activeQueuesArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        activePanel.add(activeQueuesArea, BorderLayout.CENTER);
        mainContent.add(activePanel, gbc);

        // 2. Consulted Patients
        gbc.gridy = 1; gbc.weighty = 0.25;
        Panel consultedPanel = new Panel(new BorderLayout());
        consultedPanel.add(new Label("✅ RECENTLY CONSULTED (TODAY)"), BorderLayout.NORTH);
        consultedArea = new TextArea(); consultedArea.setEditable(false);
        consultedArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        consultedPanel.add(consultedArea, BorderLayout.CENTER);
        mainContent.add(consultedPanel, gbc);

        // 3. Contact Section
        gbc.gridy = 2; gbc.weighty = 0.25;
        Panel contactPanel = new Panel(new BorderLayout());
        Label cLbl = new Label("📞 PATIENT CONTACT DIRECTORY", Label.LEFT);
        cLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        contactPanel.add(cLbl, BorderLayout.NORTH);
        
        Panel searchBar = new Panel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new Label("Search Name/Phone/Hosp ID:"));
        contactSearchField = new TextField(20); searchBar.add(contactSearchField);
        Button searchBtn = new Button("Search"); searchBtn.addActionListener(e -> searchContact()); searchBar.add(searchBtn);
        contactPanel.add(searchBar, BorderLayout.WEST);
        
        contactResultArea = new TextArea(); contactResultArea.setEditable(false);
        contactResultArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        contactPanel.add(contactResultArea, BorderLayout.CENTER);
        mainContent.add(contactPanel, gbc);

        p.add(mainContent, BorderLayout.CENTER);

        Button syncBtn = new Button("🔄 REFRESH ALL DATA");
        syncBtn.setBackground(SIDEBAR_COLOR); syncBtn.setForeground(Color.WHITE);
        syncBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        syncBtn.addActionListener(e -> syncQueues());
        p.add(syncBtn, BorderLayout.SOUTH);

        return p;
    }

    private void syncQueues() {
        try (Connection c = DBConnection.getConnection()) {
            // 1. Active Queues
            StringBuilder activeSb = new StringBuilder();
            ResultSet drs = c.createStatement().executeQuery("SELECT doctor_id, full_name FROM doctors");
            while(drs.next()){
                int did = drs.getInt(1);
                String dName = drs.getString(2);
                activeSb.append("--- [ID: ").append(did).append("] Dr. ").append(dName).append(" ---\n");
                
                String qSql = "SELECT t.token_number, p.full_name, p.phone, t.status " +
                             "FROM tokens t JOIN patients p ON t.patient_id = p.patient_id " +
                             "WHERE t.doctor_id=? AND t.token_date=? AND t.status IN ('WAITING', 'IN_PROGRESS') " +
                             "ORDER BY t.token_number ASC";
                PreparedStatement ps = c.prepareStatement(qSql);
                ps.setInt(1, did);
                ps.setString(2, LocalDate.now().format(dtf));
                ResultSet rs = ps.executeQuery();
                activeSb.append(String.format(" %-5s | %-25s | %-15s | %-12s\n", "TKN", "PATIENT", "CONTACT", "STATUS"));
                while(rs.next()){
                    activeSb.append(String.format(" %-5d | %-25s | %-15s | %-12s\n", 
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
                activeSb.append("\n");
            }
            activeQueuesArea.setText(activeSb.toString());

            // 2. Already Consulted
            StringBuilder consultedSb = new StringBuilder();
            String cSql = "SELECT t.token_number, p.full_name, d.full_name, p.phone, COALESCE(con.follow_up, 'None') " +
                          "FROM tokens t JOIN patients p ON t.patient_id = p.patient_id " +
                          "JOIN doctors d ON t.doctor_id = d.doctor_id " +
                          "LEFT JOIN consultations con ON t.patient_id = con.patient_id AND t.doctor_id = con.doctor_id AND t.token_date = con.consult_date " +
                          "WHERE t.token_date=? AND t.status = 'CONSULTED' " +
                          "ORDER BY t.token_number DESC";
            PreparedStatement cps = c.prepareStatement(cSql);
            cps.setString(1, LocalDate.now().format(dtf));
            ResultSet crs = cps.executeQuery();
            consultedSb.append(String.format(" %-5s | %-25s | %-20s | %-12s | %-12s\n", "TKN", "PATIENT", "DOCTOR", "CONTACT", "FOLLOW-UP"));
            while(crs.next()){
                consultedSb.append(String.format(" %-5d | %-25s | %-20s | %-12s | %-12s\n", 
                    crs.getInt(1), crs.getString(2), crs.getString(3), crs.getString(4), crs.getString(5)));
            }
            consultedArea.setText(consultedSb.toString());

        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    private void searchContact() {
        String query = contactSearchField.getText().trim();
        if(query.isEmpty()) return;
        try (Connection c = DBConnection.getConnection()) {
            PreparedStatement ps = c.prepareStatement("SELECT full_name, phone, email, address, hospital_number FROM patients WHERE full_name LIKE ? OR phone = ? OR hospital_number = ?");
            ps.setString(1, "%" + query + "%");
            ps.setString(2, query);
            ps.setString(3, query);
            ResultSet rs = ps.executeQuery();
            StringBuilder sb = new StringBuilder();
            while(rs.next()){
                sb.append("Name: ").append(rs.getString(1)).append("\n");
                sb.append("Phone: ").append(rs.getString(2)).append("\n");
                sb.append("Email: ").append(rs.getString(3)).append("\n");
                sb.append("Address: ").append(rs.getString(4)).append("\n");
                sb.append("Hosp ID: ").append(rs.getString(5)).append("\n");
                sb.append("----------------------------\n");
            }
            if(sb.length() == 0) sb.append("No patient found for: " + query);
            contactResultArea.setText(sb.toString());
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    private TextField tPatientId, tDoctorId, tReason;
    private Choice tPriority, tDept;
    private Panel createTokenPanel() {
        Panel p = new Panel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints(); 
        g.insets = new Insets(10,15,10,15);
        g.fill = GridBagConstraints.HORIZONTAL;
        
        int r = 0;
        g.gridx=0; g.gridy=r; p.add(new Label("Patient Phone / ID:"), g);
        g.gridx=1; tPatientId = new TextField(20); p.add(tPatientId, g);
        r++;

        g.gridx=0; g.gridy=r; p.add(new Label("Doctor ID:"), g);
        g.gridx=1; tDoctorId = new TextField(5); p.add(tDoctorId, g);
        r++;

        g.gridx=0; g.gridy=r; p.add(new Label("Department:"), g);
        g.gridx=1; tDept = new Choice();
        String[] depts = {"General OPD", "Cardiology", "Orthopedics", "Pediatrics", "Neurology", "ENT"};
        for(String d : depts) tDept.add(d);
        p.add(tDept, g);
        r++;

        g.gridx=0; g.gridy=r; p.add(new Label("Priority Level:"), g);
        g.gridx=1; tPriority = new Choice();
        tPriority.add("NORMAL"); tPriority.add("URGENT"); tPriority.add("EMERGENCY");
        p.add(tPriority, g);
        r++;

        g.gridx=0; g.gridy=r; p.add(new Label("Reason for Visit:"), g);
        g.gridx=1; tReason = new TextField(25); p.add(tReason, g);
        r++;

        g.gridy=r; g.gridwidth=2; g.gridx=0;
        Button b = new Button("GENERATE TOKEN & ACTIVATE APPOINTMENT");
        b.setBackground(new Color(39, 174, 96)); b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setPreferredSize(new Dimension(0, 45));
        
        b.addActionListener(e -> {
            String pQ = tPatientId.getText().trim();
            String dIdStr = tDoctorId.getText().trim();
            if(pQ.isEmpty() || dIdStr.isEmpty()) return;

            try (Connection c = DBConnection.getConnection()){
               // 1. Verify Patient
               PreparedStatement ps = c.prepareStatement("SELECT patient_id FROM patients WHERE phone=? OR hospital_number=?");
               ps.setString(1, pQ); ps.setString(2, pQ);
               ResultSet rs = ps.executeQuery();
               if(rs.next()){
                   int pid = rs.getInt(1);
                   int did = Integer.parseInt(dIdStr);
                   String date = LocalDate.now().format(dtf);
                   String priority = tPriority.getSelectedItem();
                   String reason = tReason.getText();
                   String dept = tDept.getSelectedItem();

                   // 2. Create Appointment
                   PreparedStatement aps = c.prepareStatement("INSERT INTO appointments (patient_id, doctor_id, department, appt_date, reason, priority, status) VALUES (?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
                   aps.setInt(1, pid); aps.setInt(2, did); aps.setString(3, dept);
                   aps.setString(4, date); aps.setString(5, reason); aps.setString(6, priority);
                   aps.setString(7, "ACTIVE");
                   aps.executeUpdate();
                   ResultSet ars = aps.getGeneratedKeys();
                   int apptId = -1; if(ars.next()) apptId = ars.getInt(1);

                   // 3. Issue Token
                   int tNo = QueueService.getNextTokenNumber(did, date, priority);
                   PreparedStatement ps2 = c.prepareStatement("INSERT INTO tokens (appt_id, patient_id, doctor_id, token_number, token_date, priority) VALUES (?,?,?,?,?,?)");
                   ps2.setInt(1, apptId); ps2.setInt(2, pid); ps2.setInt(3, did);
                   ps2.setInt(4, tNo); ps2.setString(5, date); ps2.setString(6, priority);
                   ps2.executeUpdate();

                   new MessageDialog(this, "Success", "Token #" + tNo + " issued for Dept: " + dept).setVisible(true);
                   syncQueues(); // Refresh the list
               } else {
                   new MessageDialog(this, "Not Found", "Register patient first.").setVisible(true);
               }
            } catch (Exception ex) {
                new MessageDialog(this, "Error", "Failed to issue token. Check Doctor ID.").setVisible(true);
            }
        });
        p.add(b, g);
        return p;
    }

    private TextField bInput, bConsFee, bLabFee, bMedFee, bPName, bPContact;
    private Panel createBillingPanel() {
        Panel p = new Panel(new BorderLayout(20, 20));
        p.setBackground(Color.WHITE);
        
        Panel top = new Panel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        top.add(new Label("PHONE / HOSP ID:"));
        bInput = new TextField(15); top.add(bInput);
        Button verify = new Button("Verify Patient");
        verify.setBackground(ACCENT_COLOR); verify.setForeground(Color.WHITE);
        top.add(verify);
        p.add(top, BorderLayout.NORTH);

        Panel form = new Panel(new GridBagLayout());
        form.setBackground(new Color(250, 250, 250));
        GridBagConstraints g = new GridBagConstraints(); g.insets = new Insets(10,15,10,15);
        g.fill = GridBagConstraints.HORIZONTAL;

        bPName = new TextField(30); bPName.setEditable(false);
        bPContact = new TextField(30); bPContact.setEditable(false);
        bConsFee = new TextField("500", 10);
        bLabFee = new TextField("0", 10);
        bMedFee = new TextField("0", 10);

        g.gridx=0; g.gridy=0; form.add(new Label("Patient Name:"), g);
        g.gridx=1; form.add(bPName, g);
        g.gridx=0; g.gridy=1; form.add(new Label("Contact Number:"), g);
        g.gridx=1; form.add(bPContact, g);
        g.gridx=0; g.gridy=2; form.add(new Label("Consultation Fee (₹):"), g);
        g.gridx=1; form.add(bConsFee, g);
        g.gridx=0; g.gridy=3; form.add(new Label("Lab / Test Charges (₹):"), g);
        g.gridx=1; form.add(bLabFee, g);
        g.gridx=0; g.gridy=4; form.add(new Label("Pharmacy / Others (₹):"), g);
        g.gridx=1; form.add(bMedFee, g);

        p.add(form, BorderLayout.CENTER);

        Button genBtn = new Button("GENERATE DETAILED BILL & RECEIPT");
        genBtn.setBackground(new Color(39, 174, 96)); genBtn.setForeground(Color.WHITE);
        genBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        genBtn.setPreferredSize(new Dimension(0, 50));
        p.add(genBtn, BorderLayout.SOUTH);

        verify.addActionListener(e -> {
            String q = bInput.getText().trim();
            if(q.isEmpty()) return;
            try (Connection c = DBConnection.getConnection()){
                PreparedStatement ps = c.prepareStatement("SELECT full_name, phone FROM patients WHERE phone=? OR hospital_number=?");
                ps.setString(1, q); ps.setString(2, q);
                ResultSet rs = ps.executeQuery();
                if(rs.next()){
                    bPName.setText(rs.getString(1));
                    bPContact.setText(rs.getString(2));
                } else {
                    new MessageDialog(this, "Not Found", "Invalid Phone or Hospital ID.").setVisible(true);
                }
            } catch (Exception ex) { ex.printStackTrace(); }
        });

        genBtn.addActionListener(e -> handleBillGeneration());

        return p;
    }

    private void handleBillGeneration() {
        String q = bInput.getText().trim();
        if(bPName.getText().isEmpty()) {
            new MessageDialog(this, "Error", "Please verify patient first.").setVisible(true);
            return;
        }

        try (Connection c = DBConnection.getConnection()){
            PreparedStatement ps = c.prepareStatement("SELECT patient_id, hospital_number, full_name, gender, phone, email FROM patients WHERE phone=? OR hospital_number=?");
            ps.setString(1, q); ps.setString(2, q);
            ResultSet rs = ps.executeQuery();
            if(rs.next()){
                int pid = rs.getInt(1);
                String hId = rs.getString(2);
                double cF = Double.parseDouble(bConsFee.getText());
                double lF = Double.parseDouble(bLabFee.getText());
                double mF = Double.parseDouble(bMedFee.getText());
                double total = cF + lF + mF;

                // Save to DB
                PreparedStatement ps2 = c.prepareStatement("INSERT INTO billing (patient_id, total_amount, balance_due, payment_status) VALUES (?,?,?,?)");
                ps2.setInt(1, pid); ps2.setDouble(2, total); ps2.setDouble(3, 0); ps2.setString(4, "PAID");
                ps2.executeUpdate();

                // Get Doctor Name for today if any
                String dName = "General Consultation";
                PreparedStatement ps3 = c.prepareStatement("SELECT d.full_name FROM tokens t JOIN doctors d ON t.doctor_id=d.doctor_id WHERE t.patient_id=? AND t.token_date=? LIMIT 1");
                ps3.setInt(1, pid); ps3.setString(2, LocalDate.now().format(dtf));
                ResultSet rs3 = ps3.executeQuery();
                if(rs3.next()) dName = rs3.getString(1);

                // Format Bill
                StringBuilder sb = new StringBuilder();
                sb.append("==========================================\n");
                sb.append("         MEDIFLOW MEDICAL CENTER          \n");
                sb.append("      Quality Care | Digital Health       \n");
                sb.append("==========================================\n\n");
                sb.append("DATE: ").append(LocalDate.now().format(dtf)).append("\n");
                sb.append("RECEIPT NO: MF-B-").append((int)(Math.random()*10000)).append("\n");
                sb.append("------------------------------------------\n");
                sb.append("PATIENT DETAILS:\n");
                sb.append("Name:    ").append(rs.getString("full_name")).append("\n");
                sb.append("Hosp ID: ").append(hId).append("\n");
                sb.append("Gender:  ").append(rs.getString("gender")).append("\n");
                sb.append("Contact: ").append(rs.getString("phone")).append("\n");
                sb.append("Doctor:  Dr. ").append(dName).append("\n");
                sb.append("------------------------------------------\n");
                sb.append(String.format(" %-25s | %10s\n", "DESCRIPTION", "AMOUNT"));
                sb.append("------------------------------------------\n");
                sb.append(String.format(" %-25s | %10.2f\n", "Consultation Charges", cF));
                sb.append(String.format(" %-25s | %10.2f\n", "Lab / Testing Fees", lF));
                sb.append(String.format(" %-25s | %10.2f\n", "Pharmacy / Medicines", mF));
                sb.append("------------------------------------------\n");
                sb.append(String.format(" %-25s | %10.2f\n", "TOTAL AMOUNT (INR)", total));
                sb.append("------------------------------------------\n\n");
                sb.append("Status: PAID IN FULL\n");
                sb.append("\n    Thank you for choosing MediFlow!    \n");
                sb.append("==========================================\n");

                showBillDialog(sb.toString());
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void showBillDialog(String text) {
        Dialog d = new Dialog(this, "Official Payment Receipt", true);
        d.setSize(450, 650);
        d.setLayout(new BorderLayout());
        TextArea a = new TextArea(text);
        a.setFont(new Font("Monospaced", Font.PLAIN, 14));
        a.setEditable(false);
        d.add(a, BorderLayout.CENTER);
        Button c = new Button("CLOSE & PRINT");
        c.addActionListener(e -> d.dispose());
        d.add(c, BorderLayout.SOUTH);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }
}
