package mediflow.ui;
import java.awt.*;
import java.awt.event.*;

public class MessageDialog extends Dialog {
    public MessageDialog(Frame parent, String title, String message) {
        super(parent, title, true);
        setSize(400, 250);
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        setLocationRelativeTo(parent);

        Panel content = new Panel(new BorderLayout(10, 10));
        content.setBackground(Color.WHITE);
        
        Label titleLbl = new Label(title, Label.CENTER);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 16));
        titleLbl.setForeground(new Color(44, 62, 80));
        content.add(titleLbl, BorderLayout.NORTH);

        TextArea msgArea = new TextArea(message, 5, 40, TextArea.SCROLLBARS_NONE);
        msgArea.setEditable(false);
        msgArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        msgArea.setBackground(Color.WHITE);
        content.add(msgArea, BorderLayout.CENTER);

        Button okBtn = new Button("OK");
        okBtn.setBackground(new Color(52, 152, 219));
        okBtn.setForeground(Color.WHITE);
        okBtn.addActionListener(e -> dispose());
        
        Panel btnPanel = new Panel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.add(okBtn);
        
        add(content, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { dispose(); }
        });
    }
}
