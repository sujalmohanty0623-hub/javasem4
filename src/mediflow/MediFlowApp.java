package mediflow;
import mediflow.ui.LandingFrame;

public class MediFlowApp {
    public static void main(String[] args) {
        // Run on Event Dispatch Thread for AWT/Swing safety
        java.awt.EventQueue.invokeLater(() -> {
            try {
                LandingFrame frame = new LandingFrame();
                frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
