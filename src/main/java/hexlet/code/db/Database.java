package hexlet.code.db;

import com.zaxxer.hikari.HikariDataSource;
import io.github.cdimascio.dotenv.Dotenv;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

public class Database {

  static URI readDatabaseUrl() {
    var value = Dotenv.configure().ignoreIfMissing().load().get("DATABASE_URL");
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("DATABASE_URL is not set");
    }
    return URI.create(value);
  }

  static String toJdbcUrl(URI uri) {
    var port = uri.getPort() == -1 ? "" : ":" + uri.getPort();
    var query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
    return "jdbc:postgresql://" + uri.getHost() + port + uri.getRawPath() + query;
  }

  public static HikariDataSource createDataSource() {
    var uri = readDatabaseUrl();
    var userInfo = uri.getRawUserInfo();
    if (userInfo == null || !userInfo.contains(":")) {
      throw new IllegalStateException("DATABASE_URL must contain a username and password");
    }
    var credentials = userInfo.split(":", 2);

    var config = new HikariDataSource();
    config.setJdbcUrl(toJdbcUrl(uri));
    config.setUsername(decodeCredential(credentials[0]));
    config.setPassword(decodeCredential(credentials[1]));
    return new HikariDataSource(config);
  }

  public static void migrate(DataSource dataSource) {
    Flyway.configure()
        .dataSource(dataSource)
        .load()
        .migrate();
  }

  private static String decodeCredential(String value) {
    return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
  }
}
