package com.kai.model;

import com.kai.database.TiketDAO;
import com.kai.interfaces.Login;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

public class Penumpang extends Person implements Login {
    private int id;
    private String email;
    private String tipeID;
    private String noID;
    private String noTiket;
    private String tipePenumpang;

    public Penumpang(String kode, String nama, String noHP, String username, String password,
                     int id, String email, String tipeID, String noID,
                     String noTiket, String tipePenumpang) {
        super(kode, nama, noHP, username, password);
        this.id = id;
        this.email = email;
        this.tipeID = tipeID;
        this.noID = noID;
        this.noTiket = noTiket;
        this.tipePenumpang = tipePenumpang;
    }

    public Penumpang() {
        super();
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEmail() {
        return email;
    }

    public void setTipeID(String tipeID) {
        this.tipeID = tipeID;
    }

    public String getTipeID() {
        return tipeID;
    }

    public void setNoID(String noID) {
        this.noID = noID;
    }

    public String getNoID() {
        return noID;
    }

    public void setNoTiket(String noTiket) {
        this.noTiket = noTiket;
    }

    public String getNoTiket() {
        return noTiket;
    }

    public void setTipePenumpang(String tipePenumpang) {
        this.tipePenumpang = tipePenumpang;
    }

    public String getTipePenumpang() {
        return tipePenumpang;
    }

    public Tiket pesanTiket(Kereta kereta, String nomorKursi) {
        if (kereta == null) {
            return null;
        }
        TiketDAO dao = new TiketDAO();
        String kodeBooking = dao.generateKodeBooking();
        String kursi = (nomorKursi != null && !nomorKursi.trim().isEmpty()) ? nomorKursi.trim() : "EKS-01";
        return new Tiket(
            kodeBooking,
            "MENUNGGU",
            "KAI GUI Desktop",
            LocalDate.now().toString(),
            kursi,
            kereta.hitungHargaTotal(),
            this,
            kereta
        );
    }

    public List<Tiket> lihatRiwayatTiket() {
        try {
            TiketDAO dao = new TiketDAO();
            return dao.getTiketByPenumpangId(this.id);
        } catch (SQLException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public boolean validate() {
        return getUsername() != null && !getUsername().trim().isEmpty()
            && getPassword() != null && !getPassword().isEmpty()
            && email != null && !email.trim().isEmpty();
    }

    @Override
    public String getJenisPengguna() {
        return "PENUMPANG";
    }

    @Override
    public void signUp() {
        System.out.println("Registrasi penumpang: " + getNama() + " (" + getUsername() + ")");
    }

    @Override
    public boolean signIn(String username, String password) {
        if (username == null || password == null || getPassword() == null) {
            return false;
        }
        try {
            return username.equals(getUsername()) && BCrypt.checkpw(password, getPassword());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public void signOut() {
        System.out.println("Penumpang logout: " + getUsername());
    }
}