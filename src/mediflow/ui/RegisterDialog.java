package mediflow.ui;
import mediflow.db.DBConnection;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Calendar;
import java.util.regex.Pattern;

public class RegisterDialog extends Dialog {
    private TextField nameField, dobField, phoneField, emailField;
    private TextArea addrArea;
    private Choice genderChoice, bloodChoice;
    private Checkbox seniorBox;
    private Label errorLabel;

    private final Color SUCCESS_COLOR = new Color(39, 174, 96);

    public RegisterDialog(Frame parent) {
        super(parent, "Enrollment | New Patient", true);
        setSize(600, 750);
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setLocationRelativeTo(parent);

        // Header
        Panel header = new Panel();
        header.setBackground(SUCCESS_COLOR);
        Label l = new Label("PATIENT REGISTRATION FORM", Label.CENTER);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("SansSerif", Font.BOLD, 22));
        header.add(l);
        add(header, BorderLayout.NORTH);

        add(getComponent(true), BorderLayout.CENTER);
        
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }

    public Panel getComponent(boolean asDialog) {
        Panel main = new Panel(new GridBagLayout());
        main.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 15, 8, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        
        // Error Label
        errorLabel = new Label("", Label.CENTER);
        errorLabel.setForeground(Color.RED);
        errorLabel.setFont(new Font("SansSerif", Font.BOLD | Font.ITALIC, 13));
        gbc.gridwidth = 2; gbc.gridx = 0; gbc.gridy = row++;
        main.add(errorLabel, gbc);
        gbc.gridwidth = 1;

        // Form Fields
        addFormField(main, "Full Name:", nameField = new TextField(30), row++);
        addFormField(main, "DOB (DD/MM/YYYY):", dobField = new TextField(15), row++);
        
        gbc.gridx = 0; gbc.gridy = row; main.add(createBoldLabel("Gender:"), gbc);
        gbc.gridx = 1; genderChoice = new Choice();
        genderChoice.add("Male"); genderChoice.add("Female"); genderChoice.add("Other");
        main.add(genderChoice, gbc);
        row++;

        addFormField(main, "Phone Number:", phoneField = new TextField(15), row++);
        addFormField(main, "Email Address:", emailField = new TextField(30), row++);

        gbc.gridx = 0; gbc.gridy = row; main.add(createBoldLabel("Blood Group:"), gbc);
        gbc.gridx = 1; bloodChoice = new Choice();
        String[] bgs = {"A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"};
        for (String bg : bgs) bloodChoice.add(bg);
        main.add(bloodChoice, gbc);
        row++;

        gbc.gridx = 0; gbc.gridy = row; main.add(createBoldLabel("Address:"), gbc);
        gbc.gridx = 1; addrArea = new TextArea("", 3, 30, TextArea.SCROLLBARS_VERTICAL_ONLY);
        main.add(addrArea, gbc);
        row++;

        gbc.gridx = 1; gbc.gridy = row++; seniorBox = new Checkbox("Is Senior Citizen?");
        seniorBox.setFont(new Font("SansSerif", Font.BOLD, 14));
        main.add(seniorBox, gbc);

        // Buttons
        Panel btnPanel = new Panel(new FlowLayout(FlowLayout.RIGHT, 15, 10));
        Button regBtn = new Button(asDialog ? "SUBMIT ENROLLMENT" : "SAVE PATIENT");
        regBtn.setPreferredSize(new Dimension(200, 40));
        regBtn.setBackground(SUCCESS_COLOR);
        regBtn.setForeground(Color.WHITE);
        regBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnPanel.add(regBtn);
        
        if (asDialog) {
            Button closeBtn = new Button("CANCEL");
            closeBtn.setPreferredSize(new Dimension(100, 40));
            closeBtn.setBackground(new Color(149, 165, 166));
            closeBtn.setForeground(Color.WHITE);
            closeBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
            closeBtn.addActionListener(e -> dispose());
            btnPanel.add(closeBtn);
        }
        
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        main.add(btnPanel, gbc);

        regBtn.addActionListener(e -> handleRegistration());

        return main;
    }

    private void addFormField(Panel p, String labelText, TextField field, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 15, 8, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        gbc.gridx = 0; gbc.gridy = row;
        p.add(createBoldLabel(labelText), gbc);
        
        gbc.gridx = 1;
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        p.add(field, gbc);
    }

    private Label createBoldLabel(String text) {
        Label l = new Label(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        return l;
    }

    private boolean isValidEmail(String email) {
        String emailRegex = "^[A-Za-z0-9+_.-]+@(.+)$";
        return Pattern.compile(emailRegex).matcher(email).matches();
    }

    private void handleRegistration() {
        String name = nameField.getText().trim();
        String dob = dobField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String address = addrArea.getText().trim();

        // VALIATION LOGIC
        if (name.isEmpty() || phone.isEmpty() || dob.isEmpty()) {
            errorLabel.setText("Error: Required fields (Name, DOB, Phone) are missing.");
            return;
        }
        if (!phone.matches("\\d{10}")) {
            errorLabel.setText("Error: Phone number must be exactly 10 digits.");
            return;
        }
        if (!email.isEmpty() && !isValidEmail(email)) {
            errorLabel.setText("Error: Please provide a valid email address.");
            return;
        }
        if (!dob.matches("\\d{2}/\\d{2}/\\d{4}")) {
            errorLabel.setText("Error: DOB must be in DD/MM/YYYY format.");
            return;
        }

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String hospNum = "MF-" + Calendar.getInstance().get(Calendar.YEAR) + "-" + (int)(Math.random() * 90000 + 10000);
                String password = "pass" + (int)(Math.random() * 900 + 100);

                PreparedStatement ups = c.prepareStatement("INSERT INTO users (login_id, password, role) VALUES (?, ?, 'PATIENT')", Statement.RETURN_GENERATED_KEYS);
                ups.setString(1, phone);
                ups.setString(2, password);
                ups.executeUpdate();
                ResultSet urs = ups.getGeneratedKeys();
                int uId = -1; if (urs.next()) uId = urs.getInt(1);

                PreparedStatement pps = c.prepareStatement("INSERT INTO patients (user_id, hospital_number, full_name, dob, gender, phone, email, address, blood_group, is_senior) VALUES (?,?,?,?,?,?,?,?,?,?)");
                pps.setInt(1, uId); pps.setString(2, hospNum); pps.setString(3, name);
                pps.setString(4, dob); pps.setString(5, genderChoice.getSelectedItem());
                pps.setString(6, phone); pps.setString(7, email);
                pps.setString(8, address); pps.setString(9, bloodChoice.getSelectedItem());
                pps.setBoolean(10, seniorBox.getState());
                pps.executeUpdate();

                c.commit();
                String info = "REGISTRATION SUCCESSFUL!\n\nPatient ID: " + hospNum + "\nUsername: " + phone + "\nDefault Password: " + password;
                new MessageDialog(null, "Registration Complete", info).setVisible(true);
                dispose();
            } catch (SQLException ex) { c.rollback(); throw ex; }
        } catch (SQLException e) {
            errorLabel.setText("Database Error: " + e.getMessage());
        }
    }
}
