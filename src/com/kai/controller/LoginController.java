package com.kai.controller;

import com.kai.database.PersonDAO;
import com.kai.model.Penumpang;
import com.kai.model.Person;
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
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.mindrot.jbcrypt.BCrypt;

public class LoginController {

    private static final double WINDOW_WIDTH = 1060.0;
    private static final double WINDOW_HEIGHT = 620.0;
    private static Person currentPerson; // Menyimpan akun aktif (model/class diagram Person)

    @FXML
    private TextField tfUsername;

    @FXML
    private PasswordField pfPassword;

    private final PersonDAO personDAO = new PersonDAO(); // DAO untuk akses data akun di database

    public static Person getCurrentPerson() { // Dipakai di MainWindowController (resolveUsername, muatDataTiketDariDatabase)
        return currentPerson;
    }

    public static void setCurrentPerson(Person person) { // Dipakai di MainWindowController.handleLogout() untuk mereset sesi
        currentPerson = person;
    }

    public static Penumpang getCurrentPenumpang() { // Dipakai di MainWindowController untuk mengambil data Penumpang aktif
        return (currentPerson instanceof Penumpang) ? (Penumpang) currentPerson : null;
    }

    public static void setCurrentPenumpang(Penumpang penumpang) {
        currentPerson = penumpang;
    }

    public static boolean isAdminLogin() { // Dipakai di MainWindowController untuk cek hak akses Admin
        return currentPerson != null && !(currentPerson instanceof Penumpang);
    }

    private boolean isPasswordValid(Person user, String inputPassword) {
        if (user == null || user.getPassword() == null || inputPassword == null) { // Memanggil Person.getPassword() dari class diagram
            return false;
        }
        String storedPassword = user.getPassword(); // Memanggil Person.getPassword() dari class diagram
        boolean isAdmin = !(user instanceof Penumpang);

        if (storedPassword.startsWith("$2a$") || storedPassword.startsWith("$2b$") || storedPassword.startsWith("$2y$")) {
            try {
                return BCrypt.checkpw(inputPassword, storedPassword);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        // Jika belum berupa hash BCrypt, tetap izinkan jika cocok (terutama akun admin)
        return storedPassword.equals(inputPassword) && (isAdmin || true);
    }

    private URL resolveFxml(String fileName) throws Exception { // Mencari file FXML di classpath atau folder proyek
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
    private void handleLogin(ActionEvent event) { // Memproses login pengguna saat tombol login ditekan
        String username = tfUsername.getText().trim();
        String password = pfPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Username dan Password tidak boleh kosong!");
            return;
        }

        try {
            Person user = personDAO.findPersonByUsername(username); // Memanggil PersonDAO.findPersonByUsername(String)
            if (user != null && isPasswordValid(user, password)) {
                currentPerson = user;
                String peran = LoginController.isAdminLogin() ? "Admin" : "Penumpang";
                showAlert(
                    Alert.AlertType.INFORMATION,
                    "Sukses",
                    "Login Berhasil (" + peran + ")! Selamat datang, " + user.getNama() // Memanggil Person.getNama() dari class diagram
                );

                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                MainWindowController.openMainWindow(stage, LoginController.isAdminLogin()); // Memanggil MainWindowController.openMainWindow(...)
                return;
            }

            showAlert(Alert.AlertType.ERROR, "Gagal", "Username atau Password salah!");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Terjadi kesalahan: " + e.getMessage());
        }
    }

    @FXML
    private void handleRegister(ActionEvent event) { // Membuka form sign up (signup_form.fxml)
        try {
            Parent root = FXMLLoader.load(resolveFxml("signup_form.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT));
            stage.setWidth(WINDOW_WIDTH);
            stage.setHeight(WINDOW_HEIGHT);
            stage.setTitle("Daftar Akun - KAI GUI");
            stage.centerOnScreen();
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Gagal membuka form Sign Up: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) { // Menampilkan dialog alert JavaFX
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}