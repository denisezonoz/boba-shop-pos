import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.Console;
import java.util.Arrays;

/**
 * Launches the point-of-sale application using credentials entered at startup.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public class database_app extends Application {
    /**
     * Database credentials.
     */
    private static db_setup databaseCredentials;

    /**
     * Loads the launcher view and displays the application window.
     *
     * @param stage application window
     * @throws Exception  if the launcher view cannot be loaded
     */
    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("database-view.fxml"));
        Parent root = fxmlLoader.load();
        Scene scene = new Scene(root, 1280, 820);
        database_controller controller = fxmlLoader.getController();
        controller.configure(stage, databaseCredentials, scene);
        stage.setTitle("Boba Wizards Tea House POS");
        stage.setMinWidth(1024);
        stage.setMinHeight(680);
        stage.setMaximized(true);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Reads database credentials from the terminal and launches the application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("No interactive terminal is available. Run the app from a terminal.");
            return;
        }

        String user_name = console.readLine("Enter your database username: ");
        char[] password_chars = console.readPassword("Enter your database password: ");
        if (user_name == null || password_chars == null) {
            System.err.println("Credential input was cancelled.");
            return;
        }

        String password = new String(password_chars);
        Arrays.fill(password_chars, '\0');

        databaseCredentials = new db_setup(user_name, password);
        launch(args);
    }
}
