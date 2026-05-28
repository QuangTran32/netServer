package com.example.netcafe.netserver;
public class User {
    private String username; private int balance; private String role;
    public User(String u, int b, String r) { this.username = u; this.balance = b; this.role = r; }
    public String getUsername() { return username; }
    public int getBalance() { return balance; }
    public String getRole() { return role; }
}