package mediflow.service;
import mediflow.db.DBConnection;
import java.sql.*;

public class QueueService {

    public static int getNextTokenNumber(int doctorId, String date, String priority) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            String sql = "SELECT MAX(token_number) FROM tokens WHERE doctor_id=? AND token_date=?";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setInt(1, doctorId);
            ps.setString(2, date);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) + 1;
            }
            return 1;
        }
    }

    public static String getQueueDisplay(int doctorId, String date) throws SQLException {
        StringBuilder sb = new StringBuilder();
        try (Connection c = DBConnection.getConnection()) {
            String sql = "SELECT t.token_number, p.full_name, t.status, t.priority " +
                         "FROM tokens t JOIN patients p ON t.patient_id = p.patient_id " +
                         "WHERE t.doctor_id=? AND t.token_date=? ORDER BY t.token_number ASC";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setInt(1, doctorId);
            ps.setString(2, date);
            ResultSet rs = ps.executeQuery();
            
            sb.append(String.format("%-5s | %-20s | %-12s | %-10s\n", "TKN#", "PATIENT NAME", "STATUS", "PRIORITY"));
            sb.append("------------------------------------------------------------\n");
            while (rs.next()) {
                sb.append(String.format("%-5d | %-20s | %-12s | %-10s\n", 
                    rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            }
        }
        return sb.toString();
    }

    public static int estimateWait(int tokenId, int doctorId, String date) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            // Count pending tokens before this one
            String sql = "SELECT COUNT(*) FROM tokens WHERE doctor_id=? AND token_date=? AND status='WAITING' AND token_id < ?";
            PreparedStatement ps = c.prepareStatement(sql);
            ps.setInt(1, doctorId);
            ps.setString(2, date);
            ps.setInt(3, tokenId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) * 15; // Assume 15 mins per patient
            }
            return 0;
        }
    }
}
