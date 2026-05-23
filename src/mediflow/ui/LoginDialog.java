package mediflow.ui;
import mediflow.db.DBConnection;
import mediflow.util.Session;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class LoginDialog extends Dialog {
    private TextField idField, passField;
    private Label errorLabel;
    private String role;

    private final Color PRIMARY_COLOR = new Color(44, 62, 80);
    private final Color ACCENT_COLOR = new Color(52, 152, 219);

    public LoginDialog(Frame parent, String role) {
        super(parent, "Login | " + role, true);
        this.role = role;
        setSize(450, 400);
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setLocationRelativeTo(parent);

        // Header
        Panel header = new Panel();
        header.setBackground(PRIMARY_COLOR);
        Label l = new Label(role + " AUTHENTICATION", Label.CENTER);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(l);
        add(header, BorderLayout.NORTH);

        // Form
        Panel form = new Panel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        Label idLbl = new Label("Username / ID:");
        idLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        form.add(idLbl, gbc);
        
        gbc.gridx = 1;
        idField = new TextField(20);
        idField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        form.add(idField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        Label pwLbl = new Label("Password:");
        pwLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        form.add(pwLbl, gbc);

        gbc.gridx = 1;
        passField = new TextField(20);
        passField.setEchoChar('●');
        passField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        form.add(passField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        errorLabel = new Label("", Label.CENTER);
        errorLabel.setForeground(new Color(231, 76, 60));
        errorLabel.setFont(new Font("SansSerif", Font.ITALIC, 13));
        form.add(errorLabel, gbc);

        // Buttons
        Panel btnPanel = new Panel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        Button loginBtn = new Button("SIGN IN");
        loginBtn.setPreferredSize(new Dimension(120, 40));
        loginBtn.setBackground(ACCENT_COLOR);
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFont(new Font("SansSerif", Font.BOLD, 14));

        Button cancelBtn = new Button("CANCEL");
        cancelBtn.setPreferredSize(new Dimension(120, 40));
        cancelBtn.setBackground(new Color(149, 165, 166));
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setFont(new Font("SansSerif", Font.BOLD, 14));

        btnPanel.add(loginBtn);
        btnPanel.add(cancelBtn);

        gbc.gridy = 3;
        form.add(btnPanel, gbc);

        add(form, BorderLayout.CENTER);

        loginBtn.addActionListener(e -> validateLogin());
        cancelBtn.addActionListener(e -> dispose());

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }

    private void validateLogin() {
        String loginId = idField.getText().trim();
        String password = passField.getText().trim();

        // VALIDATION
        if (loginId.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both ID and Password.");
            return;
        }

        try (Connection c = DBConnection.getConnection()) {
            String sql = "SELECT user_id, role FROM users WHERE login_id=? AND password=? AND role=?";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setString(1, loginId);
            ps.setString(2, password);
            ps.setString(3, role);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Session.userId = rs.getInt("user_id");
                Session.role = rs.getString("role");
                
                if (role.equals("PATIENT")) {
                    PreparedStatement pps = c.prepareStatement("SELECT patient_id, full_name FROM patients WHERE user_id=?");
                    pps.setInt(1, Session.userId);
                    ResultSet prs = pps.executeQuery();
                    if (prs.next()) { Session.entityId = prs.getInt(1); Session.name = prs.getString(2); }
                } else if (role.equals("DOCTOR")) {
                    PreparedStatement dps = c.prepareStatement("SELECT doctor_id, full_name FROM doctors WHERE user_id=?");
                    dps.setInt(1, Session.userId);
                    ResultSet drs = dps.executeQuery();
                    if (drs.next()) { Session.entityId = drs.getInt(1); Session.name = drs.getString(2); }
                } else {
                    Session.name = role;
                }

                dispose();
                getParent().setVisible(false);
                
                if (role.equals("PATIENT")) new PatientDashboard().setVisible(true);
                else if (role.equals("DOCTOR")) new DoctorDashboard().setVisible(true);
                else if (role.equals("RECEPTIONIST")) new ReceptionistDashboard().setVisible(true);
                else if (role.equals("ADMIN")) new AdminDashboard().setVisible(true);
                
            } else {
                errorLabel.setText("Authentication Failed: Invalid credentials.");
            }
        } catch (SQLException e) {
            errorLabel.setText("Database connection error.");
            e.printStackTrace();
        }
    }
}
