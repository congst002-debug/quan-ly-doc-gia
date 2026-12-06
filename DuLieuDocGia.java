package com.thuvien;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class DuLieuDocGia {

    @FunctionalInterface
    private interface BoThamSo {
        void gan(PreparedStatement ps) throws SQLException;
    }

    private static final DateTimeFormatter FMT_HIEN_THI = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<DateTimeFormatter> FMT_NHAN = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
    );

    private String loiCuoi = "";

    public String getLoiCuoi() {
        return loiCuoi;
    }

    public String chuanHoaNgaySinh(String ngaySinh) {
        if (ngaySinh == null) return "";
        String cleaned = ngaySinh.trim().replaceAll("[\\s-]+", "/");
        if (cleaned.isEmpty()) return "";
        LocalDate date = parseNgay(cleaned);
        return date != null ? date.format(FMT_HIEN_THI) : cleaned;
    }

    private LocalDate parseNgay(String input) {
        for (DateTimeFormatter fmt : FMT_NHAN) {
            try {
                return LocalDate.parse(input, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    public ObservableList<DocGia> layDanhSach(String tuKhoa) {
        loiCuoi = "";
        ObservableList<DocGia> ds = FXCollections.observableArrayList();
        boolean coTuKhoa = tuKhoa != null && !tuKhoa.trim().isEmpty();
        String sql = "SELECT ma_doc_gia, ho_ten, ngay_sinh, so_dien_thoai, email, trang_thai FROM doc_gia"
                + (coTuKhoa ? " WHERE ma_doc_gia LIKE ? OR ho_ten LIKE ? OR so_dien_thoai LIKE ? OR email LIKE ? OR trang_thai LIKE ?" : "")
                + " ORDER BY ma_doc_gia ASC";

        try (Connection conn = KetNoiCSDL.layKetNoi()) {
            if (conn == null) {
                loiCuoi = "KetNoiCSDL.layKetNoi() trả về null";
                return ds;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (coTuKhoa) {
                    String pat = "%" + tuKhoa.trim() + "%";
                    for (int i = 1; i <= 5; i++) ps.setString(i, pat);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date ns = rs.getDate("ngay_sinh");
                        ds.add(new DocGia(
                                rs.getString("ma_doc_gia"),
                                rs.getString("ho_ten"),
                                ns != null ? ns.toLocalDate().format(FMT_HIEN_THI) : "",
                                rs.getString("so_dien_thoai"),
                                rs.getString("email"),
                                rs.getString("trang_thai")
                        ));
                    }
                }
            }
        } catch (Exception e) {
            loiCuoi = layLoi(e);
            e.printStackTrace();
        }
        return ds;
    }

    public boolean themDocGia(DocGia dg) {
        String sql = "INSERT INTO doc_gia (ma_doc_gia, ho_ten, ngay_sinh, so_dien_thoai, email, trang_thai) VALUES (?, ?, ?, ?, ?, ?)";
        return thucThiSql(sql, ps -> {
            ps.setString(1, dg.getMaDocGia());
            ps.setString(2, dg.getHoTen());
            ganNgaySinh(ps, 3, dg.getNgaySinh());
            ps.setString(4, dg.getSoDienThoai());
            ps.setString(5, dg.getEmail());
            ps.setString(6, dg.getTrangThai());
        });
    }

    public boolean capNhatDocGia(DocGia dg) {
        String sql = "UPDATE doc_gia SET ho_ten = ?, ngay_sinh = ?, so_dien_thoai = ?, email = ?, trang_thai = ? WHERE ma_doc_gia = ?";
        return thucThiSql(sql, ps -> {
            ps.setString(1, dg.getHoTen());
            ganNgaySinh(ps, 2, dg.getNgaySinh());
            ps.setString(3, dg.getSoDienThoai());
            ps.setString(4, dg.getEmail());
            ps.setString(5, dg.getTrangThai());
            ps.setString(6, dg.getMaDocGia());
        });
    }

    public boolean xoaDocGia(String maDocGia) {
        return thucThiSql("DELETE FROM doc_gia WHERE ma_doc_gia = ?", ps -> ps.setString(1, maDocGia));
    }

    private boolean thucThiSql(String sql, BoThamSo thamSo) {
        loiCuoi = "";
        try (Connection conn = KetNoiCSDL.layKetNoi()) {
            if (conn == null) {
                loiCuoi = "KetNoiCSDL.layKetNoi() trả về null";
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                thamSo.gan(ps);
                return ps.executeUpdate() > 0;
            }
        } catch (Exception e) {
            loiCuoi = layLoi(e);
            e.printStackTrace();
            return false;
        }
    }

    private void ganNgaySinh(PreparedStatement ps, int index, String ngaySinh) throws SQLException {
        String ns = ngaySinh != null ? ngaySinh.trim() : "";
        if (ns.isEmpty()) {
            ps.setNull(index, Types.DATE);
            return;
        }
        LocalDate date = parseNgay(chuanHoaNgaySinh(ns));
        if (date == null) {
            throw new SQLException("Ngày tháng năm sinh '" + ngaySinh + "' không hợp lệ");
        }
        ps.setDate(index, Date.valueOf(date));
    }

    private String layLoi(Throwable e) {
        String msg = e.getMessage();
        return (msg != null && !msg.isBlank()) ? msg : e.toString();
    }
}