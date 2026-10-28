import io.github.cdimascio.dotenv.Dotenv;

/** Reads configuration from process environment variables and a local .env file. */
final class AppConfig {
    private static final Dotenv DOTENV = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    private AppConfig() {
    }

    static String get(String name) {
        String value = System.getenv(name);
        if (value == null) {
            value = DOTENV.get(name);
        }
        if (value != null && value.length() >= 2) {
            char quote = value.charAt(0);
            if ((quote == '\'' || quote == '"') && value.charAt(value.length() - 1) == quote) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
