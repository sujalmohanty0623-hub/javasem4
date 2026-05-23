package mediflow.util;

public class Session {
    public static int userId = -1;
    public static int entityId = -1; // doctor_id or patient_id
    public static String name = "";
    public static String role = "";

    public static void clear() {
        userId = -1;
        entityId = -1;
        name = "";
        role = "";
    }

    public static boolean isLoggedIn() {
        return userId != -1;
    }
}
