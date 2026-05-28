package com.example.netcafe.netserver;
import java.sql.Connection; import java.sql.DriverManager;
public class DatabaseHelper {
    public static Connection getConnection() throws Exception {
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/CyberGameDB", "root", "123456");    }
}