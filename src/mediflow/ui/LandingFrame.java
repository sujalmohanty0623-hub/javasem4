package mediflow.ui;
import mediflow.db.DBConnection;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;

public class LandingFrame extends Frame {
    private Label marqueeLabel;
    private TextArea noticeArea;
    private String marqueeText = "Welcome to MediFlow OPD Management System... Serving with Excellence and Care 🏥 ";
    private java.util.List<String> activeNotices = new ArrayList<>();

    // UI Colors
    private final Color PRIMARY_COLOR = new Color(44, 62, 80);    // Midnight Blue
    private final Color ACCENT_COLOR = new Color(52, 152, 219);   // Bright Blue
    private final Color BG_COLOR = new Color(236, 240, 241);       // Cloud White
    private final Color TEXT_COLOR = Color.WHITE;

    public LandingFrame() {
        setTitle("MediFlow | Excellence in Healthcare");
        setSize(1000, 700);
        setLayout(new BorderLayout());
        setBackground(BG_COLOR);

        // --- HEADER ---
        Panel headerPanel = new Panel(new GridBagLayout());
        headerPanel.setBackground(PRIMARY_COLOR);
        headerPanel.setPreferredSize(new Dimension(1000, 120));
        
        GridBagConstraints hgbc = new GridBagConstraints();
        hgbc.gridx = 0; hgbc.gridy = 0;
        Label titleLabel = new Label("🏥 MEDIFLOW AUTOMATION SYSTEM", Label.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 32));
        titleLabel.setForeground(TEXT_COLOR);
        headerPanel.add(titleLabel, hgbc);

        hgbc.gridy = 1;
        Label subTitleLabel = new Label("Precision Healthcare Management | Digital Innovation", Label.CENTER);
        subTitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        subTitleLabel.setForeground(new Color(189, 195, 199));
        headerPanel.add(subTitleLabel, hgbc);
        
        add(headerPanel, BorderLayout.NORTH);

        // --- MAIN CONTENT ---
        Panel mainContent = new Panel(new GridLayout(1, 2, 20, 0));
        mainContent.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));

        // LEFT: Notice Board
        Panel noticeWrapper = new Panel(new BorderLayout(15, 15));
        noticeWrapper.setBackground(Color.WHITE);
        
        Label noticeHeading = new Label("  📢 NEWS & UPDATES", Label.LEFT);
        noticeHeading.setFont(new Font("SansSerif", Font.BOLD, 20));
        noticeHeading.setForeground(PRIMARY_COLOR);
        noticeWrapper.add(noticeHeading, BorderLayout.NORTH);

        noticeArea = new TextArea("", 10, 40, TextArea.SCROLLBARS_VERTICAL_ONLY);
        noticeArea.setEditable(false);
        noticeArea.setFont(new Font("Monospaced", Font.PLAIN, 15));
        noticeArea.setBackground(new Color(250, 250, 250));
        noticeWrapper.add(noticeArea, BorderLayout.CENTER);
        
        mainContent.add(noticeWrapper);

        // RIGHT: Action Portal (The stylized login buttons)
        Panel portalPanel = new Panel(new GridBagLayout());
        portalPanel.setBackground(new Color(245, 247, 249));
        GridBagConstraints pgbc = new GridBagConstraints();
        pgbc.insets = new Insets(10, 20, 10, 20);
        pgbc.fill = GridBagConstraints.HORIZONTAL;
        pgbc.gridx = 0;

        Label portalTitle = new Label("ACCESS PORTAL", Label.CENTER);
        portalTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        portalTitle.setForeground(PRIMARY_COLOR);
        pgbc.gridy = 0; portalPanel.add(portalTitle, pgbc);

        String[] roles = {"ADMIN", "DOCTOR", "RECEPTIONIST", "PATIENT"};
        int row = 1;
        for (String role : roles) {
            Button btn = createStyledButton(role + " LOGIN", role.equals("ADMIN") ? new Color(192, 57, 43) : ACCENT_COLOR);
            btn.addActionListener(e -> new LoginDialog(this, role).setVisible(true));
            pgbc.gridy = row++; portalPanel.add(btn, pgbc);
        }

        Label sep = new Label("---------------- OR ----------------", Label.CENTER);
        sep.setForeground(Color.GRAY);
        pgbc.gridy = row++; portalPanel.add(sep, pgbc);

        Button regBtn = createStyledButton("NEW PATIENT REGISTRATION", new Color(39, 174, 96));
        regBtn.addActionListener(e -> new RegisterDialog(this).setVisible(true));
        pgbc.gridy = row++; portalPanel.add(regBtn, pgbc);

        mainContent.add(portalPanel);
        add(mainContent, BorderLayout.CENTER);

        // --- FOOTER ---
        Panel footerPanel = new Panel(new BorderLayout());
        marqueeLabel = new Label(marqueeText);
        marqueeLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        marqueeLabel.setBackground(Color.BLACK);
        marqueeLabel.setForeground(new Color(46, 204, 113));
        footerPanel.add(marqueeLabel, BorderLayout.NORTH);

        Label footerInfo = new Label("Support: support@mediflow.com | Emergency: 102 | OPD Hours: 8:00 AM - 9:00 PM", Label.CENTER);
        footerInfo.setFont(new Font("SansSerif", Font.PLAIN, 14));
        footerInfo.setBackground(PRIMARY_COLOR);
        footerInfo.setForeground(Color.WHITE);
        footerPanel.add(footerInfo, BorderLayout.SOUTH);
        
        add(footerPanel, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { System.exit(0); }
        });

        loadNotices();
        startMarquee();
        setLocationRelativeTo(null);
    }

    private Button createStyledButton(String text, Color bg) {
        Button b = new Button(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setPreferredSize(new Dimension(280, 45));
        return b;
    }

    private void loadNotices() {
        try (Connection c = DBConnection.getConnection()) {
            String sql = "SELECT content FROM notices WHERE is_active = TRUE ORDER BY notice_id DESC";
            Statement stmt = c.createStatement();
            ResultSet rs = stmt.executeQuery(sql);
            StringBuilder sb = new StringBuilder();
            while (rs.next()) {
                String content = rs.getString("content");
                sb.append(" ⚪ ").append(content).append("\n\n");
                activeNotices.add(content);
            }
            noticeArea.setText(sb.toString());
            if (!activeNotices.isEmpty()) {
                marqueeText = String.join(" | ", activeNotices) + " ...   ";
            }
        } catch (SQLException e) {
            noticeArea.setText("Notice system offline.");
        }
    }

    private void startMarquee() {
        Thread marqueeThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(200);
                    marqueeText = marqueeText.substring(1) + marqueeText.charAt(0);
                    EventQueue.invokeLater(() -> marqueeLabel.setText(marqueeText));
                } catch (InterruptedException e) { break; }
            }
        });
        marqueeThread.setDaemon(true);
        marqueeThread.start();
    }
}
