package com.example.netcafe.netserver;
import eu.hansolo.tilesfx.Tile; import eu.hansolo.tilesfx.TileBuilder;
import javafx.collections.FXCollections; import javafx.collections.ObservableList;
import javafx.event.ActionEvent; import javafx.fxml.FXML; import javafx.geometry.Pos;
import javafx.scene.control.*; import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*; import javafx.scene.paint.Color;
import java.io.PrintWriter; import java.sql.*; import java.util.Locale;

public class DashboardController {
    @FXML private Button btnMap, btnUser, btnFood, btnSet;
    @FXML private VBox viewMap, viewUser, viewFood, viewSet;
    @FXML private HBox tilesBox; @FXML private FlowPane pcGrid;
    @FXML private ListView<String> orderList; @FXML private TextArea chatArea; @FXML private TextField chatInput, txtRate;
    @FXML private TableView<User> tblUser; @FXML private TableColumn<User, String> colUName, colURole; @FXML private TableColumn<User, Integer> colUBal;
    @FXML private TableView<Food> tblFood; @FXML private TableColumn<Food, String> colFName; @FXML private TableColumn<Food, Integer> colFPrice, colFStock;

    @FXML public void initialize() {
        initTiles();
        for (int i=1; i<=20; i++) pcGrid.getChildren().add(createPc("PC" + String.format("%02d", i), false, ""));
        colUName.setCellValueFactory(new PropertyValueFactory<>("username")); colUBal.setCellValueFactory(new PropertyValueFactory<>("balance")); colURole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colFName.setCellValueFactory(new PropertyValueFactory<>("name")); colFPrice.setCellValueFactory(new PropertyValueFactory<>("price")); colFStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        loadUsers(); loadFoods(); txtRate.setText(String.valueOf(CyberServerApp.hourlyRate));
    }

    @FXML private void switchTab(ActionEvent e) {
        Button b = (Button) e.getSource();
        btnMap.setStyle(""); btnUser.setStyle(""); btnFood.setStyle(""); btnSet.setStyle("");
        b.setStyle("-fx-background-color: #0284c7;");
        viewMap.setVisible(b==btnMap); viewUser.setVisible(b==btnUser); viewFood.setVisible(b==btnFood); viewSet.setVisible(b==btnSet);
    }

    public void loadUsers() {
        ObservableList<User> l = FXCollections.observableArrayList();
        try (Connection c = DatabaseHelper.getConnection(); ResultSet rs = c.createStatement().executeQuery("SELECT * FROM Users")) {
            while (rs.next()) l.add(new User(rs.getString("username"), rs.getInt("balance"), rs.getString("role")));
        } catch (Exception ex) {} tblUser.setItems(l);
    }

    public void loadFoods() {
        ObservableList<Food> l = FXCollections.observableArrayList();
        try (Connection c = DatabaseHelper.getConnection(); ResultSet rs = c.createStatement().executeQuery("SELECT * FROM Foods")) {
            while (rs.next()) l.add(new Food(rs.getInt("food_id"), rs.getString("food_name"), rs.getInt("price"), 50));
        } catch (Exception ex) {} tblFood.setItems(l);
    }

    @FXML private void addUser() {
        TextInputDialog d = new TextInputDialog("khachmoi-123456-50000"); d.setHeaderText("Nhập: Tàikhoản-Mậtkhẩu-SốTiền");
        d.showAndWait().ifPresent(s -> {
            try (Connection c = DatabaseHelper.getConnection(); PreparedStatement ps = c.prepareStatement("INSERT INTO Users(username,password,balance) VALUES(?,?,?)")) {
                String[] p = s.split("-"); ps.setString(1, p[0]); ps.setString(2, p[1]); ps.setInt(3, Integer.parseInt(p[2])); ps.executeUpdate(); loadUsers();
            } catch (Exception ex) { showAlert("Lỗi thêm User"); }
        });
    }

    @FXML private void addFood() {
        TextInputDialog d = new TextInputDialog("Pessi-12000"); d.setHeaderText("Nhập: TênMón-GiáTiền");
        d.showAndWait().ifPresent(s -> {
            try (Connection c = DatabaseHelper.getConnection(); PreparedStatement ps = c.prepareStatement("INSERT INTO Foods(food_name,price) VALUES(?,?)")) {
                String[] p = s.split("-"); ps.setString(1, p[0]); ps.setInt(2, Integer.parseInt(p[1])); ps.executeUpdate(); loadFoods();
            } catch (Exception ex) { showAlert("Lỗi thêm Food"); }
        });
    }

    @FXML private void saveSet() { CyberServerApp.hourlyRate = Integer.parseInt(txtRate.getText()); showAlert("Đã lưu giá mới"); }
    private void showAlert(String m) { Alert a = new Alert(Alert.AlertType.INFORMATION, m); a.show(); }

    private void initTiles() {
        tilesBox.getChildren().addAll(
                TileBuilder.create().skinType(Tile.SkinType.CLOCK).prefSize(200, 150).title("THỜI GIAN").locale(new Locale("vi", "VN")).build(),
                TileBuilder.create().skinType(Tile.SkinType.PERCENTAGE).prefSize(200, 150).title("CÔNG SUẤT").value(25).build(),
                TileBuilder.create().skinType(Tile.SkinType.NUMBER).prefSize(200, 150).title("DOANH THU").value(1500000).build()
        );
    }

    private VBox createPc(String id, boolean isPlaying, String user) {
        VBox v = new VBox(5);
        v.setAlignment(Pos.CENTER);
        v.setPrefSize(120, 100);
        v.setId(id);

        // Mặc định gọi class pc-card bình thường
        v.getStyleClass().add("pc-card");

        Label n = new Label(id);
        n.getStyleClass().add("pc-name");

        Label s = new Label(isPlaying ? "Đang chơi:\n" + user : "Sẵn sàng");
        s.setStyle("-fx-font-size: 13px; -fx-text-fill: #94a3b8;");

        // NẾU CÓ NGƯỜI CHƠI -> Kích hoạt hiệu ứng NEON ĐỎ
        if(isPlaying) {
            v.getStyleClass().add("pc-card-active"); // Thêm class Neon Đỏ
            s.setStyle("-fx-font-size: 13px; -fx-text-fill: #fb7185; -fx-font-weight: bold;"); // Chữ đỏ
        }

        v.getChildren().addAll(n, s);
        return v;
    }

    public void updatePc(String id, boolean p, String u) {
        for (int i=0; i<pcGrid.getChildren().size(); i++)
            if (pcGrid.getChildren().get(i).getId().equals(id)) { pcGrid.getChildren().set(i, createPc(id, p, u)); break; }
    }

    public void addOrder(String pc, String f) { orderList.getItems().add(0, pc + ": " + f); }
    public void logChat(String s, String m) { chatArea.appendText(s + ": " + m + "\n"); }
    @FXML private void sendChat() {
        String m = chatInput.getText(); if(m.isEmpty()) return;
        logChat("ADMIN", m); chatInput.clear();
        for (PrintWriter out : CyberServerApp.connectedClients.values()) out.println("CHAT|ADMIN|" + m);
    }
}