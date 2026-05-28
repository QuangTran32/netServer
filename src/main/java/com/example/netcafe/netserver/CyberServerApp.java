package com.example.netcafe.netserver;
import javafx.application.Application; import javafx.application.Platform; import javafx.fxml.FXMLLoader; import javafx.scene.Parent; import javafx.scene.Scene; import javafx.stage.Stage;
import java.io.*; import java.net.*; import java.sql.*; import java.util.*; import java.util.Timer;

public class CyberServerApp extends Application {
    public static DashboardController controller;
    public static Map<String, PrintWriter> connectedClients = new HashMap<>();
    public static Map<String, String> activeUsers = new HashMap<>();
    public static int hourlyRate = 12000;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/example/netcafe/netserver/Dashboard.fxml"));
        Parent root = loader.load();
        controller = loader.getController();
        stage.setScene(new Scene(root, 1366, 768));
        stage.setTitle("FNET ADMIN SERVER - BẢN BẢO VỆ ĐỒ ÁN");
        stage.show();
        startServer(); startBilling();
    }

    private void startServer() {
        new Thread(() -> {
            try (ServerSocket ss = new ServerSocket(8888)) {
                Platform.runLater(() -> controller.logChat("HỆ THỐNG", "Server Online - Port 8888"));
                while (true) {
                    Socket s = ss.accept();
                    new Thread(() -> handle(s)).start();
                }
            } catch (Exception e) {}
        }).start();
    }

    private void handle(Socket s) {
        // MANG KHAI BÁO BIẾN RA NGOÀI KHỐI TRY
        String pcId = "";

        try (BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {

            String req; // Biến req vẫn để trong try được vì không dùng ở catch

            while ((req = in.readLine()) != null) {
                String[] p = req.split("\\|");
                switch (p[0]) {
                    case "LOGIN":
                        pcId = p[1];
                        String usr = p[2], pwd = p[3];
                        try (Connection c = DatabaseHelper.getConnection();
                             PreparedStatement ps = c.prepareStatement("SELECT balance FROM Users WHERE username=? AND password=?")) {
                            ps.setString(1, usr); ps.setString(2, pwd);
                            ResultSet rs = ps.executeQuery();
                            if (rs.next()) {
                                int bal = rs.getInt("balance");
                                if (bal > 0) {
                                    connectedClients.put(pcId, out); activeUsers.put(pcId, usr);
                                    out.println("SUCCESS|" + bal);
                                    String fPc = pcId;
                                    Platform.runLater(() -> { controller.updatePc(fPc, true, usr); controller.loadUsers(); });
                                } else out.println("FAIL|Hết tiền!");
                            } else out.println("FAIL|Sai tài khoản!");
                        }
                        break;
                    case "GET_MENU":
                        StringBuilder menu = new StringBuilder("MENU_DATA");
                        try (Connection c = DatabaseHelper.getConnection(); ResultSet rs = c.createStatement().executeQuery("SELECT * FROM Foods")) {
                            while (rs.next()) menu.append("|").append(rs.getString("food_name")).append("-").append(rs.getInt("price"));
                            out.println(menu.toString());
                        }
                        break;
                    case "ORDER_FOOD": Platform.runLater(() -> controller.addOrder(p[1], p[2])); break;
                    case "CHAT": Platform.runLater(() -> controller.logChat(p[1], p[2])); break;
                    case "LOGOUT":
                        String lPc = p[1]; activeUsers.remove(lPc); connectedClients.remove(lPc);
                        Platform.runLater(() -> { controller.updatePc(lPc, false, ""); controller.logChat("HỆ THỐNG", p[2] + " đăng xuất"); });
                        break;
                }
            }
        } catch (Exception e) {
            // KHỐI CATCH BÂY GIỜ SẼ NHÌN THẤY BIẾN pcId
            if (!pcId.isEmpty()) {
                activeUsers.remove(pcId);
                connectedClients.remove(pcId);
                String finalPcId = pcId;
                Platform.runLater(() -> controller.updatePc(finalPcId, false, ""));
            }
        }
    }

    private void startBilling() {
        new Timer(true).scheduleAtFixedRate(new TimerTask() {
            public void run() {
                if (activeUsers.isEmpty()) return;
                int cpm = hourlyRate / 60;
                try (Connection c = DatabaseHelper.getConnection();
                     PreparedStatement up = c.prepareStatement("UPDATE Users SET balance = balance - ? WHERE username = ?");
                     PreparedStatement chk = c.prepareStatement("SELECT balance FROM Users WHERE username = ?")) {
                    for (Map.Entry<String, String> e : new HashMap<>(activeUsers).entrySet()) {
                        String pc = e.getKey(), usr = e.getValue();
                        up.setInt(1, cpm); up.setString(2, usr); up.executeUpdate();
                        chk.setString(1, usr); ResultSet rs = chk.executeQuery();
                        if (rs.next() && rs.getInt("balance") <= 0) {
                            PrintWriter out = connectedClients.get(pc);
                            if (out != null) out.println("CHAT|HỆ THỐNG|Hết tiền! Đóng máy.");
                            Platform.runLater(() -> controller.updatePc(pc, false, ""));
                            activeUsers.remove(pc); connectedClients.remove(pc);
                        }
                    }
                    Platform.runLater(() -> controller.loadUsers());
                } catch (Exception ex) {}
            }
        }, 60000, 60000);
    }
    public static void main(String[] args) { launch(args); }
}