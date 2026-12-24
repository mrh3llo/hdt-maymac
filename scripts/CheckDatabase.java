import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Kết nối chỉ đọc cấu hình, chạy SELECT kiểm tra; không sửa schema/dữ liệu. */
class CheckDatabase {
    public static void main(String[] args) throws Exception {
        Properties env = new Properties();
        Path file = Path.of(".env");
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                env.load(reader);
            }
        }
        env.putAll(System.getenv());
        String url = env.getProperty("SPRING_DATASOURCE_URL");
        String user = env.getProperty("SPRING_DATASOURCE_USERNAME", env.getProperty("DB_USERNAME"));
        String password = env.getProperty("SPRING_DATASOURCE_PASSWORD", env.getProperty("DB_PASSWORD"));
        String host = env.getProperty("DB_HOST");
        if (url == null || url.isBlank()) {
            for (String key : new String[] { "DB_HOST", "DB_USERNAME", "DB_PASSWORD" }) {
                if (env.getProperty(key, "").isBlank()) {
                    System.err.println("MISSING: " + key);
                    System.exit(2);
                }
            }
            url = "jdbc:postgresql://" + host + ":" + env.getProperty("DB_PORT", "5432")
                    + "/" + env.getProperty("DB_DATABASE", "postgres")
                    + "?sslmode=" + env.getProperty("DB_SSLMODE", "require");
        }
        if (user == null || user.isBlank() || password == null || password.isBlank()) {
            System.err.println("MISSING: database username/password");
            System.exit(2);
        }
        Properties jdbc = new Properties();
        jdbc.setProperty("user", user);
        jdbc.setProperty("password", password);
        jdbc.setProperty("connectTimeout", "10");
        jdbc.setProperty("socketTimeout", "10");
        DriverManager.setLoginTimeout(15);
        try (var connection = DriverManager.getConnection(url, jdbc)) {
            connection.setReadOnly(true);
            try (var statement = connection.createStatement()) {
                statement.setQueryTimeout(10);
                try (var rs = statement.executeQuery(
                        "select current_database(), (select count(*) from information_schema.tables "
                        + "where table_schema='public' and table_name in ('nhan_vien','tai_khoan','phieu_luong'))")) {
                    rs.next();
                    System.out.println("CONNECTED; core payroll tables visible: " + rs.getInt(2) + "/3");
                }
            }
        } catch (SQLException error) {
            // Không in URL, username, mật khẩu hoặc server error có thể chứa thông tin riêng.
            System.err.println("CONNECTION_FAILED; SQLSTATE=" + error.getSQLState());
            Throwable cause = error;
            while (cause.getCause() != null) { cause = cause.getCause(); }
            System.err.println("CAUSE=" + cause.getClass().getSimpleName());
            System.exit(1);
        }
    }
}
