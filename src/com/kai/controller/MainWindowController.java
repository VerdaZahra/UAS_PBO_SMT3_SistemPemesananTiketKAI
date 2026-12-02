package com.kai.controller;

import com.kai.database.KeretaDAO;
import com.kai.database.PersonDAO;
import com.kai.database.TiketDAO;
import com.kai.model.Kereta;
import com.kai.model.KeretaEkonomi;
import com.kai.model.KeretaEksekutif;
import com.kai.model.KeretaLuxury;
import com.kai.model.Penumpang;
import com.kai.model.Person;
import com.kai.model.Tiket;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

public class MainWindowController {

    private static final double WINDOW_WIDTH = 1060.0;
    private static final double WINDOW_HEIGHT = 620.0;
    private static final String SIDEBAR_BG = "#0f1e36";
    private static final String ACCENT_BLUE = "#1d4ed8";

    private static final String[] FXML_ADMIN_PATHS = {
        "/com/resources/main_window_admin.fxml",
        "/main/resources/main_window_admin.fxml",
        "/main_window_admin.fxml"
    };
    private static final String[] FXML_PENUMPANG_PATHS = {
        "/com/resources/main_window_penumpang.fxml",
        "/main/resources/main_window_penumpang.fxml",
        "/main_window_penumpang.fxml"
    };
    private static final String[] FXML_LOGIN_PATHS = {
        "/com/resources/login_form.fxml",
        "/main/resources/login_form.fxml",
        "/login_form.fxml"
    };

    @FXML private VBox sidebarPane;
    @FXML private StackPane contentArea;
    @FXML private Button btnMenuDashboard;
    @FXML private Button btnMenuTiket;
    @FXML private Button btnMenuTambahKereta;
    @FXML private Button btnMenuRefresh;
    @FXML private Button btnMenuLogout;

    private final KeretaDAO keretaDAO = new KeretaDAO(); // DAO untuk operasi data kereta ke database
    private final TiketDAO tiketDAO = new TiketDAO(); // DAO untuk operasi data tiket ke database
    private final PersonDAO personDAO = new PersonDAO(); // DAO untuk mengambil data person/penumpang
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    private final ObservableList<Kereta> daftarKereta = FXCollections.observableArrayList();
    private final ObservableList<Tiket> daftarTiket = FXCollections.observableArrayList();

    private BorderPane rootShell;
    private StackPane mainContentPane;
    private Label lblBreadcrumb;
    private TableView<Kereta> tableJadwal;
    private TableView<Tiket> tableTiket;
    private Label lblJenisTerpilih;
    private TextArea areaDetailFasilitas;

    public static void openMainWindow(Stage stage, boolean isAdmin) { // Membuka jendela utama sesuai peran; dipanggil dari LoginController
        try {
            URL fxmlUrl = resolveFxml(isAdmin ? FXML_ADMIN_PATHS : FXML_PENUMPANG_PATHS);
            if (fxmlUrl == null) {
                throw new IOException("File FXML main window tidak ditemukan.");
            }
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            // Pakai shell buatan controller sebagai root Scene supaya layout
            // otomatis memenuhi seluruh window (tidak terjebak di dalam container FXML).
            Object ctrl = loader.getController();
            if (ctrl instanceof MainWindowController c && c.rootShell != null) {
                root = c.rootShell;
            }

            Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
            stage.setTitle(isAdmin ? "KAI System - Admin" : "KAI System - Penumpang");
            stage.setScene(scene);
            stage.setMinWidth(900);
            stage.setMinHeight(560);
            stage.setWidth(WINDOW_WIDTH);
            stage.setHeight(WINDOW_HEIGHT);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Gagal membuka jendela utama: " + e.getMessage());
            alert.showAndWait();
        }
    }

    public static void openMainWindow(Stage stage) {
        openMainWindow(stage, LoginController.isAdminLogin()); // Memanggil LoginController.isAdminLogin()
    }

    @FXML
    public void initialize() { // Inisialisasi awal saat FXML dimuat
        muatDataDariDatabase();
        bangunLayoutReferensi();
        openDashboardView();
    }

    private void bangunLayoutReferensi() { // Membangun layout utama (sidebar, top bar, area konten)
        BorderPane shell = new BorderPane();
        shell.setMinSize(0, 0);
        shell.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        shell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        shell.setStyle("-fx-background-color: #f8fafc;");

        // 1. Sidebar Kiri: menu di atas, tombol Logout di kiri bawah
        VBox sidebar = new VBox(6);
        sidebar.setPrefWidth(215);
        sidebar.setMinWidth(195);
        sidebar.setMaxWidth(215);
        sidebar.setMaxHeight(Double.MAX_VALUE);
        sidebar.setPadding(new Insets(16, 12, 16, 12));
        sidebar.setStyle("-fx-background-color: " + SIDEBAR_BG + ";");

        Label lblBrand = makeLabel("KAI System");
        lblBrand.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 0 8 12 8;");

        Label lblGroup = makeLabel("MENU");
        lblGroup.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 8 4 8;");

        Button navKereta = createSidebarButton("kereta_v2");
        navKereta.setOnAction(e -> openDashboardView());

        Button navTiket = createSidebarButton("tiket_v2");
        navTiket.setOnAction(e -> openTiketView());

        Button navRefresh = createSidebarButton("Refresh");
        navRefresh.setOnAction(e -> {
            muatDataDariDatabase();
            refreshTabel();
            showAlert(Alert.AlertType.INFORMATION, "Data dari database telah disegarkan.");
        });

        sidebar.getChildren().addAll(lblBrand, lblGroup, navKereta, navTiket);

        if (LoginController.isAdminLogin()) { // Memanggil LoginController.isAdminLogin() untuk menampilkan menu admin
            Button navTambah = createSidebarButton("Tambah kereta_v2");
            navTambah.setOnAction(e -> openTambahKeretaView());
            sidebar.getChildren().add(navTambah);
        }

        sidebar.getChildren().add(navRefresh);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button navLogout = new Button("Logout");
        navLogout.setMnemonicParsing(false);
        navLogout.setMaxWidth(Double.MAX_VALUE);
        navLogout.setAlignment(Pos.CENTER_LEFT);
        navLogout.setPadding(new Insets(9, 12, 9, 12));
        navLogout.setStyle("-fx-background-color: #1e293b; -fx-text-fill: #f8fafc; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;");
        navLogout.setOnAction(e -> handleLogout());

        sidebar.getChildren().addAll(spacer, navLogout);

        // 2. Top Bar Kanan Atas: lingkaran avatar + username
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPrefHeight(52);
        topBar.setMinHeight(52);
        topBar.setMaxWidth(Double.MAX_VALUE);
        topBar.setPadding(new Insets(10, 18, 10, 18));
        topBar.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-width: 0 0 1 0;");

        lblBreadcrumb = makeLabel("Home / kereta_v2");
        lblBreadcrumb.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px; -fx-font-weight: bold;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        String usernameText = resolveUsername();
        String inisial = usernameText.isEmpty() ? "U" : usernameText.substring(0, 1).toUpperCase(Locale.ROOT);

        Label avatarCircle = makeLabel(inisial);
        avatarCircle.setAlignment(Pos.CENTER);
        avatarCircle.setMinSize(32, 32);
        avatarCircle.setPrefSize(32, 32);
        avatarCircle.setMaxSize(32, 32);
        avatarCircle.setStyle(
                "-fx-background-color: " + ACCENT_BLUE + ";"
                        + "-fx-text-fill: white;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-size: 13px;"
                        + "-fx-background-radius: 16;"
        );

        Label lblUsername = makeLabel(usernameText);
        lblUsername.setMinWidth(Region.USE_PREF_SIZE);
        lblUsername.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px; -fx-font-weight: bold;");

        HBox userBox = new HBox(8, avatarCircle, lblUsername);
        userBox.setAlignment(Pos.CENTER_RIGHT);
        userBox.setMinWidth(Region.USE_PREF_SIZE);

        topBar.getChildren().addAll(lblBreadcrumb, topSpacer, userBox);

        // 3. Area Konten Utama
        StackPane mainContent = new StackPane();
        mainContent.setMinSize(0, 0);
        mainContent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        mainContent.setStyle("-fx-background-color: #f8fafc;");
        this.mainContentPane = mainContent;

        // Pakai BorderPane (bukan VBox) agar konten selalu mengisi sisa ruang
        BorderPane rightArea = new BorderPane();
        rightArea.setMinSize(0, 0);
        rightArea.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        rightArea.setTop(topBar);
        rightArea.setCenter(mainContent);

        shell.setLeft(sidebar);
        shell.setCenter(rightArea);
        this.rootShell = shell;
        // Shell dipasang sebagai root Scene di openMainWindow(), bukan di-nest ke container FXML.
    }

    private Label makeLabel(String text) {
        Label lbl = new Label(text);
        lbl.setMnemonicParsing(false);
        return lbl;
    }

    private Button createSidebarButton(String text) {
        Button btn = new Button(text);
        btn.setMnemonicParsing(false);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(9, 12, 9, 12));
        btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #cbd5e1; -fx-font-size: 13px; -fx-background-radius: 6; -fx-cursor: hand;");
        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white; -fx-font-size: 13px; -fx-background-radius: 6; -fx-cursor: hand;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #cbd5e1; -fx-font-size: 13px; -fx-background-radius: 6; -fx-cursor: hand;"));
        return btn;
    }

    private String resolveUsername() { // Mengambil username user aktif untuk ditampilkan di top bar
        Person p = LoginController.getCurrentPerson(); // Memanggil LoginController.getCurrentPerson()
        if (p != null && p.getUsername() != null && !p.getUsername().isBlank()) { // Memanggil Person.getUsername() dari class diagram
            return p.getUsername(); // Memanggil Person.getUsername() dari class diagram
        }
        return LoginController.isAdminLogin() ? "admin" : "guest"; // Memanggil LoginController.isAdminLogin()
    }

    public void openDashboardView() { // Menampilkan tampilan jadwal kereta dan panel detail/pemesanan
        ensureShellAttached();
        if (mainContentPane == null) return;
        if (lblBreadcrumb != null) {
            lblBreadcrumb.setText("Home / kereta_v2");
        }

        Label title = makeLabel("kereta_v2");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        TableView<Kereta> table = buildKeretaTableView();
        this.tableJadwal = table;

        ScrollPane panelDetailScroll = createDetailFasilitasPanel(true);
        panelDetailScroll.setMinWidth(260);

        SplitPane splitPane = new SplitPane(table, panelDetailScroll);
        splitPane.setDividerPositions(0.70);
        splitPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        SplitPane.setResizableWithParent(panelDetailScroll, Boolean.FALSE);
        VBox.setVgrow(splitPane, Priority.ALWAYS);

        VBox wrapper = new VBox(12, title, splitPane);
        wrapper.setPadding(new Insets(16));
        wrapper.setFillWidth(true);
        wrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setContent(wrapper);

        if (!daftarKereta.isEmpty()) {
            table.getSelectionModel().selectFirst();
            tampilkanDetailKereta(table.getSelectionModel().getSelectedItem());
        }
    }

    public void openTiketView() { // Menampilkan daftar tiket serta aksi cetak, ubah status, dan batalkan tiket
        ensureShellAttached();
        if (mainContentPane == null) return;
        if (lblBreadcrumb != null) {
            lblBreadcrumb.setText("Home / tiket_v2");
        }

        muatDataTiketDariDatabase(); // Memanggil TiketDAO.getTiketByPenumpangId(int) atau getAllTiket()

        Label title = makeLabel("tiket_v2");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        TableView<Tiket> ticketTable = new TableView<>(daftarTiket);
        this.tableTiket = ticketTable;
        ticketTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        ticketTable.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        VBox.setVgrow(ticketTable, Priority.ALWAYS);

        TableColumn<Tiket, String> colKode = createCol("kode_booking", 125, c -> safe(c.getValue().getKodeBooking())); // Memanggil Tiket.getKodeBooking() dari class diagram
        TableColumn<Tiket, String> colPenumpang = createCol("nama", 130, c ->
                c.getValue().getPenumpang() != null ? safe(c.getValue().getPenumpang().getNama()) : "-" // Memanggil Tiket.getPenumpang() & Penumpang.getNama() dari class diagram
        );
        TableColumn<Tiket, String> colKereta = createCol("nama_kereta", 145, c ->
                c.getValue().getKereta() != null ? safe(c.getValue().getKereta().getNamaKereta()) : "-" // Memanggil Tiket.getKereta() & Kereta.getNamaKereta() dari class diagram
        );
        TableColumn<Tiket, String> colKursi = createCol("nomor_kursi", 105, c -> safe(c.getValue().getNomorKursi())); // Memanggil Tiket.getNomorKursi() dari class diagram
        TableColumn<Tiket, String> colChannel = createCol("channel_pemesanan", 140, c -> safe(c.getValue().getChannelPemesanan())); // Memanggil Tiket.getChannelPemesanan() dari class diagram
        TableColumn<Tiket, String> colTgl = createCol("tgl_transaksi", 115, c -> safe(c.getValue().getTglTransaksi())); // Memanggil Tiket.getTglTransaksi() dari class diagram
        TableColumn<Tiket, String> colHarga = createCol("harga_jual", 120, c -> rupiahFormat.format(c.getValue().getHargaJual())); // Memanggil Tiket.getHargaJual() dari class diagram
        TableColumn<Tiket, String> colStatus = createCol("status", 105, c -> safe(c.getValue().getStatus())); // Memanggil Tiket.getStatus() dari class diagram

        ticketTable.getColumns().addAll(
                List.of(colKode, colPenumpang, colKereta, colKursi, colChannel, colTgl, colHarga, colStatus)
        );

        Button btnCetak = new Button("Cetak Tiket");
        btnCetak.setMnemonicParsing(false);
        btnCetak.setStyle("-fx-background-color: " + ACCENT_BLUE + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btnCetak.setOnAction(e -> handleCetakTiket(ticketTable.getSelectionModel().getSelectedItem()));

        Button btnUbahStatus = new Button("Ubah Status -> LUNAS");
        btnUbahStatus.setMnemonicParsing(false);
        btnUbahStatus.setStyle("-fx-background-color: #0f766e; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btnUbahStatus.setOnAction(e -> {
            Tiket selected = ticketTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert(Alert.AlertType.WARNING, "Pilih data tiket terlebih dahulu.");
                return;
            }
            try {
                tiketDAO.updateTiket(selected.getKodeBooking(), selected.getNomorKursi(), "LUNAS"); // Memanggil TiketDAO.updateTiket(...)
                selected.ubahStatus("LUNAS"); // Memanggil Tiket.ubahStatus(String) dari class diagram
                ticketTable.refresh();
                showAlert(Alert.AlertType.INFORMATION, "Status tiket " + selected.getKodeBooking() + " diubah menjadi LUNAS.");
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Gagal memperbarui status tiket: " + ex.getMessage());
            }
        });

        Button btnBatalkan = new Button("Batalkan Tiket");
        btnBatalkan.setMnemonicParsing(false);
        btnBatalkan.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        btnBatalkan.setOnAction(e -> {
            Tiket selected = ticketTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert(Alert.AlertType.WARNING, "Pilih data tiket terlebih dahulu.");
                return;
            }
            try {
                tiketDAO.updateTiket(selected.getKodeBooking(), selected.getNomorKursi(), "DIBATALKAN"); // Memanggil TiketDAO.updateTiket(...)
                selected.batalkan(); // Memanggil Tiket.batalkan() dari class diagram
                ticketTable.refresh();
                showAlert(Alert.AlertType.INFORMATION, "Tiket " + selected.getKodeBooking() + " dibatalkan.");
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Gagal membatalkan tiket: " + ex.getMessage());
            }
        });

        HBox actionBar = new HBox(10, btnCetak);
        // Hanya admin yang boleh melunasi tiket; penumpang tidak bisa "melunasi" tiketnya sendiri
        if (LoginController.isAdminLogin()) { // Memanggil LoginController.isAdminLogin()
            actionBar.getChildren().add(btnUbahStatus);
        }
        actionBar.getChildren().add(btnBatalkan);
        actionBar.setAlignment(Pos.CENTER_LEFT);

        VBox wrapper = new VBox(12, title, ticketTable, actionBar);
        wrapper.setPadding(new Insets(16));
        wrapper.setFillWidth(true);
        wrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setContent(wrapper);
    }

    public void openTambahKeretaView() { // Menampilkan form tambah dan hapus kereta untuk Admin
        ensureShellAttached();
        if (mainContentPane == null) return;
        if (lblBreadcrumb != null) {
            lblBreadcrumb.setText("Home / Tambah kereta_v2");
        }

        Label title = makeLabel("Tambah kereta_v2");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        TableView<Kereta> table = buildKeretaTableView();
        this.tableJadwal = table;

        VBox formPanel = new VBox(8);
        formPanel.setPadding(new Insets(12));
        formPanel.setStyle("-fx-background-color: white;");

        Label lblFormTitle = makeLabel("Input kereta_v2");
        lblFormTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        ComboBox<String> comboJenis = new ComboBox<>(
                FXCollections.observableArrayList("Ekonomi", "Eksekutif", "Luxury")
        );
        comboJenis.setValue("Ekonomi");
        comboJenis.setMaxWidth(Double.MAX_VALUE);

        TextField txtNamaKereta = createInputField("nama_kereta");
        TextField txtAsal = createInputField("stasiun_asal");
        TextField txtTujuan = createInputField("stasiun_tujuan");
        TextField txtBerangkat = createInputField("waktu_berangkat (mis. 08:00)");
        TextField txtTiba = createInputField("waktu_tiba (mis. 16:30)");
        TextField txtDurasi = createInputField("durasi (mis. 8j 30m)");
        TextField txtHargaDasar = createInputField("harga_dasar (mis. 250000)");

        Label lblAttr1 = createFieldLabel("jenis_kursi:");
        TextField txtAttr1 = createInputField("Standar / Reclining Seat / Sleeper");

        Label lblAttr2 = createFieldLabel("posisi_kursi:");
        TextField txtAttr2 = createInputField("A-B / C-D / ya / tidak");

        comboJenis.valueProperty().addListener((obs, oldVal, jenisBaru) -> {
            if ("Eksekutif".equalsIgnoreCase(jenisBaru)) {
                lblAttr1.setText("tipe_reclining_seat:");
                lblAttr2.setText("fasilitas_layanan:");
            } else if ("Luxury".equalsIgnoreCase(jenisBaru)) {
                lblAttr1.setText("layanan_sleeper:");
                lblAttr2.setText("akses_lounge (true/false):");
            } else {
                lblAttr1.setText("jenis_kursi:");
                lblAttr2.setText("posisi_kursi:");
            }
        });

        Button btnSimpan = new Button("Simpan");
        btnSimpan.setMnemonicParsing(false);
        btnSimpan.setMaxWidth(Double.MAX_VALUE);
        btnSimpan.setStyle("-fx-background-color: " + ACCENT_BLUE + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9; -fx-cursor: hand;");
        btnSimpan.setOnAction(e -> {
            try {
                String jenis = comboJenis.getValue();
                String namaKereta = txtNamaKereta.getText().trim();
                String asal = txtAsal.getText().trim();
                String tujuan = txtTujuan.getText().trim();
                String berangkat = txtBerangkat.getText().trim();
                String tiba = txtTiba.getText().trim();
                String durasi = txtDurasi.getText().trim();

                if (namaKereta.isEmpty() || asal.isEmpty() || tujuan.isEmpty() || berangkat.isEmpty()) {
                    showAlert(Alert.AlertType.WARNING, "Lengkapi nama_kereta, stasiun_asal, stasiun_tujuan, dan waktu_berangkat.");
                    return;
                }

                double hargaDasar = Double.parseDouble(txtHargaDasar.getText().trim());
                String attr1 = txtAttr1.getText().trim();
                String attr2 = txtAttr2.getText().trim();

                Kereta keretaBaru = buatObjekKereta(
                        jenis, namaKereta, asal, tujuan, berangkat, tiba, durasi, hargaDasar, attr1, attr2
                );
                keretaDAO.insertKereta(keretaBaru); // Memanggil KeretaDAO.insertKereta(Kereta)
                muatDataKeretaDariDatabase();
                table.getSelectionModel().selectLast();
                showAlert(Alert.AlertType.INFORMATION,
                        "Kereta " + keretaBaru.getNamaKereta() + " berhasil disimpan ke database."); // Memanggil Kereta.getNamaKereta() dari class diagram
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.ERROR, "harga_dasar harus berupa angka.");
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Gagal menyimpan kereta ke database: " + ex.getMessage());
            }
        });

        Button btnHapus = new Button("Hapus Kereta");
        btnHapus.setMnemonicParsing(false);
        btnHapus.setMaxWidth(Double.MAX_VALUE);
        btnHapus.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9; -fx-cursor: hand;");
        btnHapus.setOnAction(e -> {
            Kereta terpilih = table.getSelectionModel().getSelectedItem();
            if (terpilih == null) {
                showAlert(Alert.AlertType.WARNING, "Pilih kereta yang ingin dihapus pada tabel terlebih dahulu.");
                return;
            }
            try {
                keretaDAO.deleteKereta(terpilih.getId()); // Memanggil KeretaDAO.deleteKereta(int) & Kereta.getId()
                muatDataKeretaDariDatabase(); // Memanggil KeretaDAO.getAllKereta()
                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Kereta " + terpilih.getNamaKereta() + " berhasil dihapus dari database." // Memanggil Kereta.getNamaKereta() dari class diagram
                );
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Gagal menghapus kereta dari database: " + ex.getMessage());
            }
        });

        GridPane gridForm = new GridPane();
        gridForm.setHgap(8);
        gridForm.setVgap(6);
        ColumnConstraints colLabel = new ColumnConstraints();
        colLabel.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints colField = new ColumnConstraints();
        colField.setHgrow(Priority.ALWAYS);
        colField.setFillWidth(true);
        gridForm.getColumnConstraints().addAll(colLabel, colField);
        txtNamaKereta.setMaxWidth(Double.MAX_VALUE);
        txtAsal.setMaxWidth(Double.MAX_VALUE);
        txtTujuan.setMaxWidth(Double.MAX_VALUE);
        txtBerangkat.setMaxWidth(Double.MAX_VALUE);
        txtTiba.setMaxWidth(Double.MAX_VALUE);
        txtDurasi.setMaxWidth(Double.MAX_VALUE);
        txtHargaDasar.setMaxWidth(Double.MAX_VALUE);
        txtAttr1.setMaxWidth(Double.MAX_VALUE);
        txtAttr2.setMaxWidth(Double.MAX_VALUE);

        gridForm.add(createFieldLabel("jenis_kereta:"), 0, 0);
        gridForm.add(comboJenis, 1, 0);
        gridForm.add(createFieldLabel("nama_kereta:"), 0, 1);
        gridForm.add(txtNamaKereta, 1, 1);
        gridForm.add(createFieldLabel("stasiun_asal:"), 0, 2);
        gridForm.add(txtAsal, 1, 2);
        gridForm.add(createFieldLabel("stasiun_tujuan:"), 0, 3);
        gridForm.add(txtTujuan, 1, 3);
        gridForm.add(createFieldLabel("waktu_berangkat:"), 0, 4);
        gridForm.add(txtBerangkat, 1, 4);
        gridForm.add(createFieldLabel("waktu_tiba:"), 0, 5);
        gridForm.add(txtTiba, 1, 5);
        gridForm.add(createFieldLabel("durasi:"), 0, 6);
        gridForm.add(txtDurasi, 1, 6);
        gridForm.add(createFieldLabel("harga_dasar:"), 0, 7);
        gridForm.add(txtHargaDasar, 1, 7);
        gridForm.add(lblAttr1, 0, 8);
        gridForm.add(txtAttr1, 1, 8);
        gridForm.add(lblAttr2, 0, 9);
        gridForm.add(txtAttr2, 1, 9);

        formPanel.getChildren().addAll(lblFormTitle, gridForm, btnSimpan, btnHapus);

        ScrollPane formScroll = new ScrollPane(formPanel);
        formScroll.setFitToWidth(true);
        formScroll.setMinWidth(320);
        formScroll.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: #e2e8f0;");

        SplitPane splitPane = new SplitPane(table, formScroll);
        splitPane.setDividerPositions(0.62);
        splitPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        SplitPane.setResizableWithParent(formScroll, Boolean.FALSE);
        VBox.setVgrow(splitPane, Priority.ALWAYS);

        VBox wrapper = new VBox(12, title, splitPane);
        wrapper.setPadding(new Insets(16));
        wrapper.setFillWidth(true);
        wrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setContent(wrapper);
    }

    private TableView<Kereta> buildKeretaTableView() { // Menyusun tabel jadwal kereta
        TableView<Kereta> table = new TableView<>(daftarKereta);
        // CONSTRAINED: kolom otomatis melebar mengisi seluruh lebar tabel (tanpa ruang kosong di kanan)
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        TableColumn<Kereta, String> colNama = createCol("nama_kereta", 135, c -> safe(c.getValue().getNamaKereta())); // Memanggil Kereta.getNamaKereta() dari class diagram
        TableColumn<Kereta, String> colJenis = createCol("jenis_kereta", 95, c -> safe(c.getValue().getJenisKereta())); // Memanggil Kereta.getJenisKereta()
        TableColumn<Kereta, String> colAsal = createCol("stasiun_asal", 105, c -> safe(c.getValue().getStasiunAsal())); // Memanggil Kereta.getStasiunAsal() dari class diagram
        TableColumn<Kereta, String> colTujuan = createCol("stasiun_tujuan", 115, c -> safe(c.getValue().getStasiunTujuan())); // Memanggil Kereta.getStasiunTujuan() dari class diagram
        TableColumn<Kereta, String> colBerangkat = createCol("waktu_berangkat", 110, c -> safe(c.getValue().getWaktuBerangkat())); // Memanggil Kereta.getWaktuBerangkat() dari class diagram
        TableColumn<Kereta, String> colHarga = createCol("harga_jual", 110, c -> rupiahFormat.format(c.getValue().hitungHargaTotal())); // Memanggil Kereta.hitungHargaTotal() dari class diagram
        TableColumn<Kereta, String> colFasilitas = createCol("fasilitas", 220, c -> safe(c.getValue().getInfoFasilitas())); // Memanggil Kereta.getInfoFasilitas()

        table.getColumns().addAll(List.of(colNama, colJenis, colAsal, colTujuan, colBerangkat, colHarga, colFasilitas));

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            tampilkanDetailKereta(selected);
        });

        return table;
    }

    private <T> TableColumn<T, String> createCol(String title, double prefWidth,
                                                 Function<TableColumn.CellDataFeatures<T, String>, String> extractor) {
        TableColumn<T, String> col = new TableColumn<>(title);
        // prefWidth = bobot lebar relatif; minWidth kecil agar kolom bisa menyesuaikan lebar tabel
        col.setMinWidth(60);
        col.setPrefWidth(prefWidth);
        col.setCellValueFactory(c -> new SimpleStringProperty(extractor.apply(c)));
        return col;
    }

    private ScrollPane createDetailFasilitasPanel(boolean allowBooking) { // Membangun panel detail fasilitas dan form pemesanan tiket
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: white;");

        Label lblTitle = makeLabel("Fasilitas");
        lblTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        lblJenisTerpilih = makeLabel("jenis_kereta: -");
        lblJenisTerpilih.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + ACCENT_BLUE + ";");

        areaDetailFasilitas = new TextArea();
        areaDetailFasilitas.setEditable(false);
        areaDetailFasilitas.setWrapText(true);
        areaDetailFasilitas.setPrefHeight(165);
        areaDetailFasilitas.setMinHeight(140);
        areaDetailFasilitas.setMaxHeight(200);

        box.getChildren().addAll(lblTitle, lblJenisTerpilih, areaDetailFasilitas);

        if (allowBooking) {
            TextField txtNamaPenumpang = createInputField("nama");
            TextField txtNomorKursi = createInputField("nomor_kursi");

            Penumpang penumpangLogin = LoginController.getCurrentPenumpang(); // Memanggil LoginController.getCurrentPenumpang()
            if (penumpangLogin != null && penumpangLogin.getNama() != null) { // Memanggil Penumpang.getNama() dari class diagram
                txtNamaPenumpang.setText(penumpangLogin.getNama()); // Memanggil Penumpang.getNama() dari class diagram
            }

            Button btnPesan = new Button("Pesan Tiket");
            btnPesan.setMnemonicParsing(false);
            btnPesan.setMaxWidth(Double.MAX_VALUE);
            btnPesan.setStyle("-fx-background-color: " + ACCENT_BLUE + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9; -fx-cursor: hand;");
            btnPesan.setOnAction(e -> {
                Kereta terpilih = tableJadwal != null ? tableJadwal.getSelectionModel().getSelectedItem() : null;
                if (terpilih == null) {
                    showAlert(Alert.AlertType.WARNING, "Pilih jadwal kereta terlebih dahulu.");
                    return;
                }

                String namaInput = txtNamaPenumpang.getText().trim();
                String nomorKursi = txtNomorKursi.getText().trim();
                if (nomorKursi.isEmpty()) {
                    showAlert(Alert.AlertType.WARNING, "Masukkan nomor_kursi terlebih dahulu.");
                    return;
                }

                try {
                    Penumpang penumpang = resolvePenumpangUntukTransaksi(namaInput);
                    if (penumpang == null) {
                        showAlert(Alert.AlertType.ERROR, "Data penumpang tidak ditemukan di database.");
                        return;
                    }

                    // Nomor kursi tidak boleh sama dengan tiket aktif lain pada kereta yang sama
                    nomorKursi = nomorKursi.toUpperCase(Locale.ROOT);
                    if (tiketDAO.isKursiTerpakai(terpilih.getId(), nomorKursi)) { // Memanggil TiketDAO.isKursiTerpakai(...) & Kereta.getId()
                        showAlert(Alert.AlertType.WARNING,
                                "Kursi " + nomorKursi + " pada kereta " + terpilih.getNamaKereta() // Memanggil Kereta.getNamaKereta() dari class diagram
                                        + " sudah dipesan.\nPilih nomor kursi lain.");
                        txtNomorKursi.requestFocus();
                        txtNomorKursi.selectAll();
                        return;
                    }

                    String kodeBooking = tiketDAO.generateKodeBooking(); // Memanggil TiketDAO.generateKodeBooking()
                    double hargaJual = terpilih.hitungHargaTotal(); // Memanggil Kereta.hitungHargaTotal() dari class diagram
                    Tiket tiketBaru = new Tiket( // Memanggil constructor Tiket dari class diagram
                            kodeBooking,
                            "LUNAS",
                            "KAI GUI Desktop",
                            LocalDate.now().toString(),
                            nomorKursi,
                            hargaJual,
                            penumpang,
                            terpilih
                    );

                    tiketDAO.insertTiket(tiketBaru); // Memanggil TiketDAO.insertTiket(Tiket)
                    tiketBaru.cetakTiket(); // Memanggil Tiket.cetakTiket() dari interface Cetak di class diagram
                    tiketBaru.cetakStruk(); // Memanggil Tiket.cetakStruk() dari interface Cetak di class diagram
                    muatDataTiketDariDatabase(); // Memanggil TiketDAO.getTiketByPenumpangId(int) atau getAllTiket()
                    txtNomorKursi.clear();

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Tiket tersimpan ke database.\n"
                                    + "kode_booking : " + tiketBaru.getKodeBooking() + "\n" // Memanggil Tiket.getKodeBooking() dari class diagram
                                    + "nama         : " + penumpang.getNama() + "\n" // Memanggil Penumpang.getNama() dari class diagram
                                    + "nama_kereta  : " + terpilih.getNamaKereta() + "\n" // Memanggil Kereta.getNamaKereta() dari class diagram
                                    + "nomor_kursi  : " + tiketBaru.getNomorKursi() + "\n" // Memanggil Tiket.getNomorKursi() dari class diagram
                                    + "harga_jual   : " + rupiahFormat.format(tiketBaru.getHargaJual()) // Memanggil Tiket.getHargaJual() dari class diagram
                    );
                } catch (SQLException ex) {
                    showAlert(Alert.AlertType.ERROR, "Gagal menyimpan tiket: " + ex.getMessage());
                }
            });

            box.getChildren().addAll(
                    createFieldLabel("nama:"),
                    txtNamaPenumpang,
                    createFieldLabel("nomor_kursi:"),
                    txtNomorKursi,
                    btnPesan
            );
        }

        ScrollPane scrollPane = new ScrollPane(box);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white; -fx-background: white; -fx-border-color: #e2e8f0;");
        return scrollPane;
    }

    private Penumpang resolvePenumpangUntukTransaksi(String namaInput) throws SQLException { // Menentukan Penumpang untuk transaksi tiket
        Penumpang loggedIn = LoginController.getCurrentPenumpang(); // Memanggil LoginController.getCurrentPenumpang()
        if (loggedIn != null) {
            return loggedIn;
        }
        List<Person> semua = personDAO.getAllPerson(); // Memanggil PersonDAO.getAllPerson()
        if (!namaInput.isEmpty()) {
            for (Person p : semua) {
                if (p instanceof Penumpang && p.getNama() != null // Memanggil Person.getNama() dari class diagram
                        && p.getNama().equalsIgnoreCase(namaInput)) { // Memanggil Person.getNama() dari class diagram
                    return (Penumpang) p;
                }
            }
        }
        for (Person p : semua) {
            if (p instanceof Penumpang) {
                return (Penumpang) p;
            }
        }
        return null;
    }

    private void tampilkanDetailKereta(Kereta kereta) { // Menampilkan detail kereta terpilih di panel kanan
        if (lblJenisTerpilih == null || areaDetailFasilitas == null) return;
        if (kereta == null) {
            lblJenisTerpilih.setText("jenis_kereta: -");
            areaDetailFasilitas.setText("Silakan pilih salah satu baris kereta pada tabel.");
            return;
        }
        lblJenisTerpilih.setText("jenis_kereta: " + kereta.getJenisKereta()); // Memanggil Kereta.getJenisKereta()
        areaDetailFasilitas.setText(kereta.getRingkasanDetail()); // Memanggil Kereta.getRingkasanDetail()
    }

    private Kereta buatObjekKereta(String jenis, String namaKereta, String asal, String tujuan,
                                   String berangkat, String tiba, String durasi, double hargaDasar,
                                   String attr1, String attr2) { // Membuat objek subclass Kereta sesuai jenis
        if ("Eksekutif".equalsIgnoreCase(jenis)) {
            String reclining = attr1.isEmpty() ? "Reclining Seat" : attr1;
            String layanan = attr2.isEmpty() ? "Bantal & Selimut" : attr2;
            return new KeretaEksekutif(namaKereta, asal, tujuan, berangkat, tiba, durasi, hargaDasar, reclining, layanan);
        } else if ("Luxury".equalsIgnoreCase(jenis)) {
            String sleeper = attr1.isEmpty() ? "Makan & Minuman Gratis" : attr1;
            boolean lounge = Boolean.parseBoolean(attr2);
            return new KeretaLuxury(namaKereta, asal, tujuan, berangkat, tiba, durasi, hargaDasar, sleeper, lounge);
        } else {
            String jenisKursi = attr1.isEmpty() ? "Standar" : attr1;
            String posisiKursi = attr2.isEmpty() ? "A-B" : attr2;
            return new KeretaEkonomi(namaKereta, asal, tujuan, berangkat, tiba, durasi, hargaDasar, jenisKursi, posisiKursi);
        }
    }

    private void handleCetakTiket(Tiket tiket) { // Menyimpan e-tiket ke file HTML dan membukanya di browser
        if (tiket == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih data tiket terlebih dahulu untuk dicetak.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Simpan Tiket");
        fileChooser.setInitialFileName("E-Tiket-" + tiket.getKodeBooking() + ".html"); // Memanggil Tiket.getKodeBooking() dari class diagram
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("E-Tiket (*.html)", "*.html"));

        Window owner = mainContentPane != null && mainContentPane.getScene() != null ? mainContentPane.getScene().getWindow() : null;
        File file = fileChooser.showSaveDialog(owner);
        if (file == null) return;

        try {
            Files.writeString(file.toPath(), buildTiketHtml(tiket), StandardCharsets.UTF_8);
            try {
                if (java.awt.Desktop.isDesktopSupported()) {
                    java.awt.Desktop.getDesktop().browse(file.toURI());
                }
            } catch (Exception ignore) {
                // gagal membuka browser tidak masalah, file tetap tersimpan
            }
            showAlert(Alert.AlertType.INFORMATION,
                    "E-Tiket berhasil disimpan ke:\n" + file.getAbsolutePath()
                            + "\n\nTekan Ctrl+P di browser lalu pilih 'Save as PDF' bila ingin versi PDF.");
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal mencetak tiket: " + e.getMessage());
        }
    }

    private String buildTiketHtml(Tiket t) { // Merangkai konten HTML e-tiket dari objek Tiket, Penumpang, dan Kereta
        Kereta k = t.getKereta(); // Memanggil Tiket.getKereta() dari class diagram
        Penumpang p = t.getPenumpang(); // Memanggil Tiket.getPenumpang() dari class diagram

        String namaPnp = p != null ? esc(p.getNama()) : "-"; // Memanggil Penumpang.getNama() dari class diagram
        String namaKr = k != null ? esc(k.getNamaKereta()) : "-"; // Memanggil Kereta.getNamaKereta() dari class diagram
        String jenisKr = k != null ? esc(k.getJenisKereta()) : "-"; // Memanggil Kereta.getJenisKereta()
        String asal = k != null ? esc(k.getStasiunAsal()) : "-"; // Memanggil Kereta.getStasiunAsal() dari class diagram
        String tujuan = k != null ? esc(k.getStasiunTujuan()) : "-"; // Memanggil Kereta.getStasiunTujuan() dari class diagram
        String berangkat = k != null ? esc(k.getWaktuBerangkat()) : "-"; // Memanggil Kereta.getWaktuBerangkat() dari class diagram
        String status = safe(t.getStatus()); // Memanggil Tiket.getStatus() dari class diagram
        String statusColor = "DIBATALKAN".equalsIgnoreCase(status) ? "#dc2626" : "#16a34a";

        String css = """
                *{box-sizing:border-box}
                body{font-family:'Segoe UI',Arial,sans-serif;color:#1f2937;background:#fff;margin:0;padding:32px}
                .page{max-width:800px;margin:0 auto}
                h1{font-size:20px;color:#4b5563;margin:0 0 18px}
                h2{font-size:14px;font-weight:500;margin:22px 0 8px}
                .muted{color:#6b7280;font-size:12px}
                .kode{font-size:22px;font-weight:700;color:#1d4ed8;margin-top:2px}
                .row{display:flex;gap:40px}
                .row>div{flex:1}
                table.kv td{padding:2px 0;font-size:12px;color:#4b5563;vertical-align:top}
                table.kv td:first-child{width:120px}
                .card{border:1px solid #e5e7eb;border-radius:12px;padding:16px 18px}
                .train{font-size:15px;font-weight:600}
                .route{display:flex;align-items:center;gap:10px;margin:14px 0 6px}
                .route .code{font-weight:700;font-size:15px}
                .line{flex:1;height:2px;background:#e5e7eb;position:relative}
                .dot{width:10px;height:10px;border-radius:50%;border:2px solid #1d4ed8}
                .dot.fill{background:#1d4ed8}
                .between{display:flex;justify-content:space-between;font-size:12px;color:#6b7280}
                table.pnp{width:100%;border-collapse:collapse;border:1px solid #e5e7eb;border-radius:12px;overflow:hidden}
                table.pnp th{background:#f9fafb;text-align:left;font-size:12px;padding:10px 12px;border-bottom:1px solid #e5e7eb}
                table.pnp td{font-size:12px;padding:10px 12px}
                @media print{body{padding:0}}
                """;

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"id\"><head><meta charset=\"UTF-8\">")
          .append("<title>E-Tiket ").append(esc(t.getKodeBooking())).append("</title>") // Memanggil Tiket.getKodeBooking() dari class diagram
          .append("<style>").append(css).append("</style></head><body><div class=\"page\">");

        sb.append("<h1>E-Tiket Kereta Api</h1>")
          .append("<div class=\"muted\">Kode Booking</div>")
          .append("<div class=\"kode\">").append(esc(t.getKodeBooking())).append("</div>"); // Memanggil Tiket.getKodeBooking() dari class diagram

        sb.append("<div class=\"row\" style=\"margin-top:22px\">")
          .append("<div><h2>Detail Pemesanan</h2><table class=\"kv\">")
          .append("<tr><td>Pemesan</td><td>: ").append(namaPnp).append("</td></tr>")
          .append("</table></div>")
          .append("<div><h2>Detail Transaksi</h2><table class=\"kv\">")
          .append("<tr><td>Status</td><td style=\"color:").append(statusColor).append(";font-weight:700\">: ")
          .append(esc(status)).append("</td></tr>")
          .append("<tr><td>Pemesanan di</td><td>: ").append(esc(t.getChannelPemesanan())).append("</td></tr>") // Memanggil Tiket.getChannelPemesanan() dari class diagram
          .append("<tr><td>Tanggal Transaksi</td><td>: ").append(esc(t.getTglTransaksi())).append("</td></tr>") // Memanggil Tiket.getTglTransaksi() dari class diagram
          .append("<tr><td>Harga</td><td>: ").append(esc(rupiahFormat.format(t.getHargaJual()))).append("</td></tr>") // Memanggil Tiket.getHargaJual() dari class diagram
          .append("</table></div></div>");

        sb.append("<h2>Detail Keberangkatan</h2><div class=\"card\">")
          .append("<div class=\"train\">").append(namaKr).append("</div>")
          .append("<div class=\"muted\">").append(jenisKr).append("</div>")
          .append("<div class=\"between\" style=\"margin-top:14px\"><span>").append(asal).append("</span><span>")
          .append(tujuan).append("</span></div>")
          .append("<div class=\"route\">")
          .append("<span class=\"dot\"></span><span class=\"line\"></span><span class=\"dot fill\"></span></div>")
          .append("<div class=\"muted\">Berangkat: <b style=\"color:#111827\">").append(berangkat).append("</b></div>")
          .append("</div>");

        sb.append("<h2>Detail Penumpang</h2><table class=\"pnp\"><tr>")
          .append("<th>No</th><th>Nama</th><th>Nomor Kursi</th></tr>")
          .append("<tr><td>1</td><td>").append(namaPnp).append("</td><td>")
          .append(esc(t.getNomorKursi())).append("</td></tr></table>"); // Memanggil Tiket.getNomorKursi() dari class diagram

        sb.append("</div></body></html>");
        return sb.toString();
    }

    private String esc(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private void handleLogout() { // Menghapus sesi login dan kembali ke halaman login
        try {
            LoginController.setCurrentPerson(null); // Memanggil LoginController.setCurrentPerson(Person)
            URL loginUrl = resolveFxml(FXML_LOGIN_PATHS);
            if (loginUrl == null) {
                throw new IOException("File FXML login tidak ditemukan.");
            }
            Parent loginRoot = FXMLLoader.load(loginUrl);
            Node refNode = rootShell != null ? rootShell : mainContentPane;
            Stage stage = (Stage) refNode.getScene().getWindow();
            stage.setTitle("KAI System - Login");
            stage.setScene(new Scene(loginRoot, WINDOW_WIDTH, WINDOW_HEIGHT));
            stage.setWidth(WINDOW_WIDTH);
            stage.setHeight(WINDOW_HEIGHT);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal kembali ke halaman login: " + e.getMessage());
        }
    }

    private void ensureShellAttached() {
        if (rootShell != null && rootShell.getScene() != null && rootShell.getScene().getRoot() != rootShell) {
            rootShell.getScene().setRoot(rootShell);
        }
    }

    private void muatDataDariDatabase() { // Memuat ulang data kereta dan tiket dari database
        muatDataKeretaDariDatabase(); // Memanggil KeretaDAO.getAllKereta()
        muatDataTiketDariDatabase(); // Memanggil TiketDAO.getTiketByPenumpangId(int) atau getAllTiket()
    }

    private void muatDataKeretaDariDatabase() { // Memuat daftar kereta dari database
        try {
            List<Kereta> items = keretaDAO.getAllKereta(); // Memanggil KeretaDAO.getAllKereta()
            daftarKereta.setAll(items);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Gagal memuat kereta dari database: " + e.getMessage());
        }
    }

    private void muatDataTiketDariDatabase() { // Memuat daftar tiket sesuai user yang login
        try {
            List<Tiket> items;
            Penumpang penumpangLogin = LoginController.getCurrentPenumpang(); // Memanggil LoginController.getCurrentPenumpang()
            if (penumpangLogin != null && penumpangLogin.getId() > 0) { // Memanggil Penumpang.getId() dari class diagram
                items = tiketDAO.getTiketByPenumpangId(penumpangLogin.getId()); // Memanggil TiketDAO.getTiketByPenumpangId(int) & Penumpang.getId()
            } else {
                items = tiketDAO.getAllTiket(); // Memanggil TiketDAO.getAllTiket()
            }
            daftarTiket.setAll(items);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Gagal memuat tiket dari database: " + e.getMessage());
        }
    }

    private void refreshTabel() {
        if (tableJadwal != null) {
            tableJadwal.refresh();
        }
        if (tableTiket != null) {
            tableTiket.refresh();
        }
    }

    private void setContent(Node node) {
        if (mainContentPane != null) {
            mainContentPane.getChildren().setAll(node);
        }
    }

    private Label createFieldLabel(String text) {
        Label lbl = makeLabel(text);
        lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        return lbl;
    }

    private TextField createInputField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        return field;
    }

    private String safe(String value) {
        return value != null ? value : "";
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.showAndWait();
    }

    private static URL resolveFxml(String[] candidates) {
        for (String path : candidates) {
            URL url = MainWindowController.class.getResource(path);
            if (url != null) {
                return url;
            }
        }
        return null;
    }
}