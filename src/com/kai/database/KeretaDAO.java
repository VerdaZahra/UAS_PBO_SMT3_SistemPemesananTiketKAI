package com.kai.database;

import com.kai.model.Kereta;
import com.kai.model.KeretaEkonomi;
import com.kai.model.KeretaEksekutif;
import com.kai.model.KeretaLuxury;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KeretaDAO {

    public List<Kereta> getAllKereta() throws SQLException {
        List<Kereta> list = new ArrayList<>();
        String sql = "SELECT k.id, k.nama_kereta, k.stasiun_asal, k.stasiun_tujuan, " +
                     "k.waktu_berangkat, k.waktu_tiba, k.durasi, k.harga_dasar, " +
                     "ek.jenis_kursi, ek.posisi_kursi, " +
                     "eks.tipe_reclining_seat, eks.fasilitas_layanan, " +
                     "lux.layanan_sleeper, lux.akses_lounge " +
                     "FROM public.kereta_v2 k " +
                     "LEFT JOIN public.kereta_ekonomi_v2 ek ON k.id = ek.kereta_id " +
                     "LEFT JOIN public.kereta_eksekutif_v2 eks ON k.id = eks.kereta_id " +
                     "LEFT JOIN public.kereta_luxury_v2 lux ON k.id = lux.kereta_id " +
                     "ORDER BY k.id ASC";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Kereta kereta;
                if (rs.getString("layanan_sleeper") != null) {
                    KeretaLuxury lux = new KeretaLuxury(
                        rs.getString("nama_kereta"),
                        rs.getString("stasiun_asal"),
                        rs.getString("stasiun_tujuan"),
                        rs.getString("waktu_berangkat"),
                        rs.getString("waktu_tiba"),
                        rs.getString("durasi"),
                        rs.getDouble("harga_dasar"),
                        rs.getString("layanan_sleeper"),
                        rs.getBoolean("akses_lounge")
                    );
                    kereta = lux;
                } else if (rs.getString("tipe_reclining_seat") != null) {
                    KeretaEksekutif eks = new KeretaEksekutif(
                        rs.getString("nama_kereta"),
                        rs.getString("stasiun_asal"),
                        rs.getString("stasiun_tujuan"),
                        rs.getString("waktu_berangkat"),
                        rs.getString("waktu_tiba"),
                        rs.getString("durasi"),
                        rs.getDouble("harga_dasar"),
                        rs.getString("tipe_reclining_seat"),
                        rs.getString("fasilitas_layanan")
                    );
                    kereta = eks;
                } else {
                    KeretaEkonomi ek = new KeretaEkonomi(
                        rs.getString("nama_kereta"),
                        rs.getString("stasiun_asal"),
                        rs.getString("stasiun_tujuan"),
                        rs.getString("waktu_berangkat"),
                        rs.getString("waktu_tiba"),
                        rs.getString("durasi"),
                        rs.getDouble("harga_dasar"),
                        rs.getString("jenis_kursi") != null ? rs.getString("jenis_kursi") : "Standar",
                        rs.getString("posisi_kursi") != null ? rs.getString("posisi_kursi") : "A-B"
                    );
                    kereta = ek;
                }
                kereta.setId(rs.getInt("id"));
                list.add(kereta);
            }
        }
        return list;
    }

    public int insertKereta(Kereta kereta) throws SQLException {
        String insertBase = "INSERT INTO public.kereta_v2 " +
                            "(nama_kereta, stasiun_asal, stasiun_tujuan, waktu_berangkat, waktu_tiba, durasi, harga_dasar) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int newId;
                try (PreparedStatement pstmt = conn.prepareStatement(insertBase)) {
                    pstmt.setString(1, kereta.getNamaKereta());
                    pstmt.setString(2, kereta.getStasiunAsal());
                    pstmt.setString(3, kereta.getStasiunTujuan());
                    pstmt.setString(4, kereta.getWaktuBerangkat());
                    pstmt.setString(5, kereta.getWaktuTiba());
                    pstmt.setString(6, kereta.getDurasi());
                    pstmt.setDouble(7, kereta.getHargaDasar());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Gagal mendapatkan ID kereta baru.");
                        }
                        newId = rs.getInt("id");
                    }
                }

                if (kereta instanceof KeretaEkonomi) {
                    KeretaEkonomi ek = (KeretaEkonomi) kereta;
                    String sqlSub = "INSERT INTO public.kereta_ekonomi_v2 (kereta_id, jenis_kursi, posisi_kursi) VALUES (?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlSub)) {
                        ps.setInt(1, newId);
                        ps.setString(2, ek.getJenisKursi());
                        ps.setString(3, ek.getPosisiKursi());
                        ps.executeUpdate();
                    }
                } else if (kereta instanceof KeretaEksekutif) {
                    KeretaEksekutif eks = (KeretaEksekutif) kereta;
                    String sqlSub = "INSERT INTO public.kereta_eksekutif_v2 (kereta_id, tipe_reclining_seat, fasilitas_layanan) VALUES (?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlSub)) {
                        ps.setInt(1, newId);
                        ps.setString(2, eks.getTipeRecliningSeat());
                        ps.setString(3, eks.getFasilitasLayanan());
                        ps.executeUpdate();
                    }
                } else if (kereta instanceof KeretaLuxury) {
                    KeretaLuxury lux = (KeretaLuxury) kereta;
                    String sqlSub = "INSERT INTO public.kereta_luxury_v2 (kereta_id, layanan_sleeper, akses_lounge) VALUES (?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlSub)) {
                        ps.setInt(1, newId);
                        ps.setString(2, lux.getLayananSleeper());
                        ps.setBoolean(3, lux.isAksesLounge());
                        ps.executeUpdate();
                    }
                }

                kereta.setId(newId);
                conn.commit();
                return newId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void updateKereta(Kereta kereta) throws SQLException {
        String sql = "UPDATE public.kereta_v2 SET " +
                     "nama_kereta = ?, stasiun_asal = ?, stasiun_tujuan = ?, " +
                     "waktu_berangkat = ?, waktu_tiba = ?, durasi = ?, harga_dasar = ? " +
                     "WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, kereta.getNamaKereta());
            pstmt.setString(2, kereta.getStasiunAsal());
            pstmt.setString(3, kereta.getStasiunTujuan());
            pstmt.setString(4, kereta.getWaktuBerangkat());
            pstmt.setString(5, kereta.getWaktuTiba());
            pstmt.setString(6, kereta.getDurasi());
            pstmt.setDouble(7, kereta.getHargaDasar());
            pstmt.setInt(8, kereta.getId());
            pstmt.executeUpdate();
        }
    }

    public void deleteKereta(int keretaId) throws SQLException {
        String sql = "DELETE FROM public.kereta_v2 WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, keretaId);
            pstmt.executeUpdate();
        }
    }
}