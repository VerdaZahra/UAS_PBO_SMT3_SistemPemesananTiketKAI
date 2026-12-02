package com.kai.controller;

import com.kai.database.PersonDAO;
import com.kai.model.Penumpang;
import java.io.FileNotFoundException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.mindrot.jbcrypt.BCrypt;

public class SignUpController {

    private static final double WINDOW_WIDTH = 1060.0;
    private static final double WINDOW_HEIGHT = 620.0;

    @FXML
    private TextField tfNama;

    @FXML
    private TextField tfNoHP;

    @FXML
    private TextField tfEmail;

    @FXML
    private ComboBox<String> cbTipeID;

    @FXML
    private TextField tfNoID;

    @FXML
    private ComboBox<String> cbTipePenumpang;

    @FXML
    private TextField tfUsername;

    @FXML
    private PasswordField pfPassword;

    @FXML
    private PasswordField pfKonfirmasiPassword;

    private final PersonDAO personDAO = new PersonDAO(); // DAO untuk cek username, kode penumpang, dan simpan akun

    @FXML
    public void initialize() { // Mengisi opsi awal ComboBox tipe identitas dan tipe penumpang
        cbTipeID.getItems().setAll("KTP", "SIM", "Paspor");
        cbTipePenumpang.getItems().setAll("Dewasa", "Anak", "Lansia", "Reduksi");
    }

    private URL resolveFxml(String fileName) throws Exception { // Mencari lokasi file FXML
        String cleanName = Paths.get(fileName).getFileName().toString();

        String[] classpathCandidates = {
            "/com/resources/" + cleanName,
            "/resources/" + cleanName,
            "/" + cleanName
        };
        for (String candidate : classpathCandidates) {
            URL url = getClass().getResource(candidate);
            if (url != null) {
                return url;
            }
        }

        Path[] fileCandidates = {
            Paths.get("src/com/resources", cleanName),
            Paths.get("src/resources", cleanName),
            Paths.get("resources", cleanName)
        };
        for (Path p : fileCandidates) {
            if (Files.exists(p)) {
                return p.toUri().toURL();
            }
        }

        Path comResources = Paths.get("src/com/resources");
        if (Files.exists(comResources)) {
            try (Stream<Path> walk = Files.walk(comResources)) {
                Path found = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equalsIgnoreCase(cleanName))
                    .findFirst()
                    .orElse(null);
                if (found != null) {
                    return found.toUri().toURL();
                }
            }
        }

        throw new FileNotFoundException(
            "FXML tidak ditemukan: " + cleanName + " (pastikan ada di src/com/resources/" + cleanName + ")"
        );
    }

    @FXML
    private void handleSignUp(ActionEvent event) { // Memvalidasi dan menyimpan akun Penumpang baru
        String nama = tfNama.getText().trim();
        String noHP = tfNoHP.getText().trim();
        String email = tfEmail.getText().trim();
        String tipeID = cbTipeID.getValue();
        String noID = tfNoID.getText().trim();
        String tipePenumpang = cbTipePenumpang.getValue();
        String username = tfUsername.getText().trim();
        String password = pfPassword.getText();
        String konfirmasi = pfKonfirmasiPassword.getText();

        if (nama.isEmpty() || noHP.isEmpty() || email.isEmpty()
                || tipeID == null || noID.isEmpty() || tipePenumpang == null
                || username.isEmpty() || password.isEmpty() || konfirmasi.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Semua field wajib diisi!");
            return;
        }

        if (password.length() < 6) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Password minimal 6 karakter!");
            return;
        }

        if (!password.equals(konfirmasi)) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Password dan konfirmasi password tidak cocok!");
            return;
        }

        try {
            if (personDAO.isUsernameExists(username)) { // Memanggil PersonDAO.isUsernameExists(String)
                showAlert(Alert.AlertType.ERROR, "Gagal", "Username sudah digunakan. Pilih username lain.");
                return;
            }

            String kode = personDAO.generateKodePenumpang(); // Memanggil PersonDAO.generateKodePenumpang()
            String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

            Penumpang penumpangBaru = new Penumpang( // Memanggil constructor Penumpang dari class diagram
                kode,
                nama,
                noHP,
                username,
                hashedPassword,
                0,
                email,
                tipeID,
                noID,
                null,
                tipePenumpang
            );

            personDAO.savePerson(penumpangBaru); // Memanggil PersonDAO.savePerson(Person)
            showAlert(Alert.AlertType.INFORMATION, "Sukses", "Akun berhasil dibuat! Silakan login.");
            pindahKeLogin(event);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Gagal mendaftar: " + e.getMessage());
        }
    }

    @FXML
    private void handleKembaliLogin(ActionEvent event) { // Kembali ke halaman login saat tombol diklik
        try {
            pindahKeLogin(event);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Gagal kembali ke login: " + e.getMessage());
        }
    }

    private void pindahKeLogin(ActionEvent event) throws Exception { // Memuat login_form.fxml
        Parent root = FXMLLoader.load(resolveFxml("login_form.fxml"));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT));
        stage.setWidth(WINDOW_WIDTH);
        stage.setHeight(WINDOW_HEIGHT);
        stage.setTitle("Sistem Pemesanan Tiket Kereta Api - KAI GUI");
        stage.centerOnScreen();
        stage.show();
    }

    private void showAlert(Alert.AlertType type, String title, String message) { // Menampilkan dialog alert JavaFX
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}