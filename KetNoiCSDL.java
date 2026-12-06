package com.thuvien;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class KetNoiCSDL {
    private static final String URL = "jdbc:mysql://localhost:3306/quan_ly_thu_vien?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "123456789";

    public static Connection layKetNoi() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {
        String sql = "SELECT ma_doc_gia, ho_ten, trang_thai FROM doc_gia";
        try (Connection conn = layKetNoi();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("ketnoicsdl");
            while (rs.next()) {
                System.out.println(
                        rs.getString("ma_doc_gia") + " | " +
                                rs.getString("ho_ten") + " | " +
                                rs.getString("trang_thai")
                );
            }
        } catch (SQLException e) {
            System.err.println("Lỗi kết nối/truy vấn: " + e.getMessage());
        }
    }
}