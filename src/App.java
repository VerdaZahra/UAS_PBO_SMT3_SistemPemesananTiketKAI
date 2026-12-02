import java.io.FileNotFoundException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private URL resolveFxml(String fileName) throws Exception {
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

    @Override
    public void start(Stage primaryStage) {
        try {
            Parent root = FXMLLoader.load(resolveFxml("login_form.fxml"));
            Scene scene = new Scene(root, 1060, 620);
            primaryStage.setTitle("Sistem Pemesanan Tiket Kereta Api - KAI GUI");
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}