package com.kai.database;

import com.kai.model.Penumpang;
import com.kai.model.Person;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PersonDAO {

    public boolean isUsernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM public.person_v2 WHERE username = ? LIMIT 1";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public String generateKodePenumpang() {
        String shortId = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "PNP-" + shortId;
    }

    public Person findPersonByUsername(String username) throws SQLException {
        Penumpang penumpang = findPenumpangByUsername(username);
        if (penumpang != null) {
            return penumpang;
        }

        String sql = "SELECT kode, nama, nohp, username, password FROM public.person_v2 WHERE username = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Person(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("nohp"),
                        rs.getString("username"),
                        rs.getString("password")
                    ) {
                        @Override
                        public String getJenisPengguna() {
                            return "ADMIN";
                        }

                        @Override
                        public boolean validate() {
                            return getUsername() != null && !getUsername().trim().isEmpty()
                                && getPassword() != null && !getPassword().isEmpty();
                        }
                    };
                }
            }
        }
        return null;
    }

    public Penumpang findPenumpangByUsername(String username) throws SQLException {
        String sql = "SELECT p.kode, p.nama, p.nohp, p.username, p.password, " +
                     "pn.id, pn.email, pn.tipe_id, pn.no_id, pn.no_tiket, pn.tipe_penumpang " +
                     "FROM public.person_v2 p " +
                     "JOIN public.penumpang_v2 pn ON p.kode = pn.kode " +
                     "WHERE p.username = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Penumpang(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("nohp"),
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getInt("id"),
                        rs.getString("email"),
                        rs.getString("tipe_id"),
                        rs.getString("no_id"),
                        rs.getString("no_tiket"),
                        rs.getString("tipe_penumpang")
                    );
                }
            }
        }
        return null;
    }

    public List<Person> getAllPerson() throws SQLException {
        List<Person> personList = new ArrayList<>();
        String sql = "SELECT p.kode, p.nama, p.nohp, p.username, p.password, " +
                     "pn.id, pn.email, pn.tipe_id, pn.no_id, pn.no_tiket, pn.tipe_penumpang " +
                     "FROM public.person_v2 p " +
                     "JOIN public.penumpang_v2 pn ON p.kode = pn.kode";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                personList.add(new Penumpang(
                    rs.getString("kode"),
                    rs.getString("nama"),
                    rs.getString("nohp"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getInt("id"),
                    rs.getString("email"),
                    rs.getString("tipe_id"),
                    rs.getString("no_id"),
                    rs.getString("no_tiket"),
                    rs.getString("tipe_penumpang")
                ));
            }
        }
        return personList;
    }

    public void savePerson(Person person) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String personSql = "INSERT INTO public.person_v2 (kode, nama, nohp, username, password) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(personSql)) {
                    pstmt.setString(1, person.getKode());
                    pstmt.setString(2, person.getNama());
                    pstmt.setString(3, person.getNoHP());
                    pstmt.setString(4, person.getUsername());
                    pstmt.setString(5, person.getPassword());
                    pstmt.executeUpdate();
                }

                if (person instanceof Penumpang) {
                    Penumpang p = (Penumpang) person;
                    String subSql = "INSERT INTO public.penumpang_v2 (kode, email, tipe_id, no_id, no_tiket, tipe_penumpang) " +
                                   "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";
                    try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                        subStmt.setString(1, p.getKode());
                        subStmt.setString(2, p.getEmail());
                        subStmt.setString(3, p.getTipeID());
                        subStmt.setString(4, p.getNoID());
                        subStmt.setString(5, p.getNoTiket());
                        subStmt.setString(6, p.getTipePenumpang());
                        try (ResultSet rs = subStmt.executeQuery()) {
                            if (rs.next()) {
                                p.setId(rs.getInt("id"));
                            }
                        }
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void deletePerson(String kode) throws SQLException {
        String sql = "DELETE FROM public.person_v2 WHERE kode = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, kode);
            stmt.executeUpdate();
        }
    }
}