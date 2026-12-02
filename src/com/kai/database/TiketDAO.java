package com.kai.database;

import com.kai.model.Kereta;
import com.kai.model.KeretaEkonomi;
import com.kai.model.Penumpang;
import com.kai.model.Tiket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TiketDAO {

    public String generateKodeBooking() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "KAI-" + suffix;
    }

    public void insertTiket(Tiket tiket) throws SQLException {
        if (tiket.getPenumpang() == null || tiket.getKereta() == null) {
            throw new SQLException("Penumpang dan Kereta wajib diisi sebelum menyimpan tiket.");
        }

        String kursi = normalisasiKursi(tiket.getNomorKursi());
        if (kursi.isEmpty()) {
            throw new SQLException("Nomor kursi wajib diisi.");
        }
        tiket.setNomorKursi(kursi);

        double hargaJual = tiket.getKereta().hitungHargaTotal();
        tiket.setHargaJual(hargaJual);

        String insertSql = "INSERT INTO public.tiket_v2 " +
                           "(kode_booking, status, channel_pemesanan, tgl_transaksi, nomor_kursi, harga_jual, penumpang_id, kereta_id) " +
                           "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        String updatePenumpangSql = "UPDATE public.penumpang_v2 SET no_tiket = ? WHERE id = ?";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (isKursiTerpakai(conn, tiket.getKereta().getId(), kursi, null)) {
                    throw new SQLException("Kursi " + kursi + " pada kereta "
                            + tiket.getKereta().getNamaKereta() + " sudah dipesan. Pilih nomor kursi lain.");
                }

                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    pstmt.setString(1, tiket.getKodeBooking());
                    pstmt.setString(2, tiket.getStatus());
                    pstmt.setString(3, tiket.getChannelPemesanan());
                    pstmt.setString(4, tiket.getTglTransaksi());
                    pstmt.setString(5, tiket.getNomorKursi());
                    pstmt.setDouble(6, hargaJual);
                    pstmt.setInt(7, tiket.getPenumpang().getId());
                    pstmt.setInt(8, tiket.getKereta().getId());
                    pstmt.executeUpdate();
                }

                try (PreparedStatement upStmt = conn.prepareStatement(updatePenumpangSql)) {
                    upStmt.setString(1, tiket.getKodeBooking());
                    upStmt.setInt(2, tiket.getPenumpang().getId());
                    upStmt.executeUpdate();
                }

                tiket.getPenumpang().setNoTiket(tiket.getKodeBooking());
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                // 23505 = unique_violation: dua pemesan menyimpan kursi yang sama di waktu bersamaan
                if ("23505".equals(e.getSQLState())) {
                    throw new SQLException("Kursi " + kursi + " baru saja dipesan orang lain. Pilih nomor kursi lain.", e);
                }
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** Samakan format kursi supaya "a1", " A1 " dan "A1" dianggap sama. */
    private String normalisasiKursi(String nomorKursi) {
        return nomorKursi == null ? "" : nomorKursi.trim().toUpperCase();
    }

    /**
     * Cek apakah kursi sudah dipakai tiket aktif (status bukan DIBATALKAN) pada kereta yang sama.
     * excludeKodeBooking dipakai saat update, agar tiket itu sendiri tidak dianggap bentrok.
     */
    private boolean isKursiTerpakai(Connection conn, int keretaId, String kursi, String excludeKodeBooking)
            throws SQLException {
        String sql = "SELECT 1 FROM public.tiket_v2 "
                + "WHERE kereta_id = ? AND UPPER(TRIM(nomor_kursi)) = ? "
                + "AND status <> 'DIBATALKAN' "
                + "AND (?::text IS NULL OR kode_booking <> ?) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, keretaId);
            ps.setString(2, kursi);
            ps.setString(3, excludeKodeBooking);
            ps.setString(4, excludeKodeBooking);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isKursiTerpakai(int keretaId, String nomorKursi) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            return isKursiTerpakai(conn, keretaId, normalisasiKursi(nomorKursi), null);
        }
    }

    public List<Tiket> getAllTiket() throws SQLException {
        List<Tiket> list = new ArrayList<>();
        String sql = "SELECT t.kode_booking, t.status, t.channel_pemesanan, t.tgl_transaksi, " +
                     "t.nomor_kursi, t.harga_jual, " +
                     "p.kode, p.nama, p.nohp, p.username, p.password, " +
                     "pn.id AS penumpang_id, pn.email, pn.tipe_id, pn.no_id, pn.no_tiket, pn.tipe_penumpang, " +
                     "k.id AS kereta_id, k.nama_kereta, k.stasiun_asal, k.stasiun_tujuan, " +
                     "k.waktu_berangkat, k.waktu_tiba, k.durasi, k.harga_dasar " +
                     "FROM public.tiket_v2 t " +
                     "JOIN public.penumpang_v2 pn ON t.penumpang_id = pn.id " +
                     "JOIN public.person_v2 p ON pn.kode = p.kode " +
                     "JOIN public.kereta_v2 k ON t.kereta_id = k.id " +
                     "ORDER BY t.id DESC";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Penumpang penumpang = new Penumpang(
                    rs.getString("kode"),
                    rs.getString("nama"),
                    rs.getString("nohp"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getInt("penumpang_id"),
                    rs.getString("email"),
                    rs.getString("tipe_id"),
                    rs.getString("no_id"),
                    rs.getString("no_tiket"),
                    rs.getString("tipe_penumpang")
                );

                Kereta kereta = new KeretaEkonomi(
                    rs.getString("nama_kereta"),
                    rs.getString("stasiun_asal"),
                    rs.getString("stasiun_tujuan"),
                    rs.getString("waktu_berangkat"),
                    rs.getString("waktu_tiba"),
                    rs.getString("durasi"),
                    rs.getDouble("harga_dasar"),
                    "Standar",
                    "A-B"
                );
                kereta.setId(rs.getInt("kereta_id"));

                Tiket tiket = new Tiket(
                    rs.getString("kode_booking"),
                    rs.getString("status"),
                    rs.getString("channel_pemesanan"),
                    rs.getString("tgl_transaksi"),
                    rs.getString("nomor_kursi"),
                    rs.getDouble("harga_jual"),
                    penumpang,
                    kereta
                );
                list.add(tiket);
            }
        }
        return list;
    }

    public List<Tiket> getTiketByPenumpangId(int penumpangId) throws SQLException {
        List<Tiket> list = new ArrayList<>();
        String sql = "SELECT t.kode_booking, t.status, t.channel_pemesanan, t.tgl_transaksi, " +
                     "t.nomor_kursi, t.harga_jual, " +
                     "p.kode, p.nama, p.nohp, p.username, p.password, " +
                     "pn.id AS penumpang_id, pn.email, pn.tipe_id, pn.no_id, pn.no_tiket, pn.tipe_penumpang, " +
                     "k.id AS kereta_id, k.nama_kereta, k.stasiun_asal, k.stasiun_tujuan, " +
                     "k.waktu_berangkat, k.waktu_tiba, k.durasi, k.harga_dasar " +
                     "FROM public.tiket_v2 t " +
                     "JOIN public.penumpang_v2 pn ON t.penumpang_id = pn.id " +
                     "JOIN public.person_v2 p ON pn.kode = p.kode " +
                     "JOIN public.kereta_v2 k ON t.kereta_id = k.id " +
                     "WHERE t.penumpang_id = ? " +
                     "ORDER BY t.id DESC";

        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, penumpangId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Penumpang penumpang = new Penumpang(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("nohp"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getInt("penumpang_id"),
                        rs.getString("email"),
                        rs.getString("tipe_id"),
                        rs.getString("no_id"),
                        rs.getString("no_tiket"),
                        rs.getString("tipe_penumpang")
                    );

                    Kereta kereta = new KeretaEkonomi(
                        rs.getString("nama_kereta"),
                        rs.getString("stasiun_asal"),
                        rs.getString("stasiun_tujuan"),
                        rs.getString("waktu_berangkat"),
                        rs.getString("waktu_tiba"),
                        rs.getString("durasi"),
                        rs.getDouble("harga_dasar"),
                        "Standar",
                        "A-B"
                    );
                    kereta.setId(rs.getInt("kereta_id"));

                    Tiket tiket = new Tiket(
                        rs.getString("kode_booking"),
                        rs.getString("status"),
                        rs.getString("channel_pemesanan"),
                        rs.getString("tgl_transaksi"),
                        rs.getString("nomor_kursi"),
                        rs.getDouble("harga_jual"),
                        penumpang,
                        kereta
                    );
                    list.add(tiket);
                }
            }
        }
        return list;
    }

    public void updateTiket(String kodeBooking, String nomorKursi, String status) throws SQLException {
        String kursi = normalisasiKursi(nomorKursi);
        String sql = "UPDATE public.tiket_v2 SET nomor_kursi = ?, status = ? WHERE kode_booking = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Mengaktifkan kembali tiket (mis. DIBATALKAN -> LUNAS) atau mengganti kursi
            // tidak boleh bentrok dengan tiket aktif lain pada kereta yang sama.
            if (!"DIBATALKAN".equalsIgnoreCase(status)) {
                String cari = "SELECT kereta_id FROM public.tiket_v2 WHERE kode_booking = ?";
                try (PreparedStatement ps = conn.prepareStatement(cari)) {
                    ps.setString(1, kodeBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && isKursiTerpakai(conn, rs.getInt("kereta_id"), kursi, kodeBooking)) {
                            throw new SQLException("Kursi " + kursi + " sudah dipesan tiket lain pada kereta ini.");
                        }
                    }
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, kursi);
                pstmt.setString(2, status);
                pstmt.setString(3, kodeBooking);
                pstmt.executeUpdate();
            } catch (SQLException e) {
                if ("23505".equals(e.getSQLState())) {
                    throw new SQLException("Kursi " + kursi + " sudah dipesan tiket lain pada kereta ini.", e);
                }
                throw e;
            }
        }
    }

    public void deleteTiket(String kodeBooking) throws SQLException {
        String sql = "DELETE FROM public.tiket_v2 WHERE kode_booking = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, kodeBooking);
            pstmt.executeUpdate();
        }
    }
}