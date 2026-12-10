package hexlet.code.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import javax.sql.DataSource;

public class FlightSeeder {
  public static void seed(DataSource dataSource) throws SQLException {
    var cities = CityRepository.findAll(dataSource);
    var today = LocalDate.now(ZoneOffset.UTC);
    var departureHours = List.of(9, 17);
    var airlines = List.of("SU", "DP", "S7", "U6");
    var sql = readInsertSql();

    try (var connection = dataSource.getConnection();
        var insert = connection.prepareStatement(sql)) {
      connection.setAutoCommit(false);

      for (int day = 0; day < 30; day++) {
        var date = today.plusDays(day);
        int number = 1000;

        for (var origin : cities) {
          for (var destination : cities) {
            if (origin.code().equals(destination.code())) {
              continue;
            }

            for (int hour : departureHours) {
              var departureAt = date.atTime(hour, 0).atOffset(ZoneOffset.UTC);
              var airline = airlines.get(number % airlines.size());
              queueFlight(insert, origin.code(), destination.code(), departureAt, airline, number);
              number++;
            }
          }
        }
      }

      insert.executeBatch();
      connection.commit();
    }
  }

  private static void queueFlight(
      PreparedStatement insert,
      String originCode,
      String destinationCode,
      OffsetDateTime departureAt,
      String airlineCode,
      int number)
      throws SQLException {
    var id =
        "%s-%s-%s-%02d"
            .formatted(
                originCode, destinationCode, departureAt.toLocalDate(), departureAt.getHour());

    insert.setString(1, id);
    insert.setString(2, airlineCode + number);
    insert.setString(3, airlineCode);
    insert.setString(4, originCode);
    insert.setString(5, destinationCode);
    insert.setObject(6, departureAt);
    insert.setObject(7, departureAt.plusHours(2));
    insert.setInt(8, 5400);
    insert.setInt(9, 100);
    insert.addBatch();
  }

  private static String readInsertSql() {
    try (var file = FlightSeeder.class.getResourceAsStream("/db/seed_flights.sql")) {
      if (file == null) {
        throw new IllegalStateException("Missing resource: /db/seed_flights.sql");
      }
      return new String(file.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException("Could not read /db/seed_flights.sql", e);
    }
  }
}
