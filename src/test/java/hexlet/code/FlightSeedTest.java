package hexlet.code;

import static hexlet.code.TestHttpClient.get;
import static org.assertj.core.api.Assertions.assertThat;

import hexlet.code.db.Database;
import org.junit.jupiter.api.Test;

public class FlightSeedTest {

  @Test
  void startupLoadsFlightsFromMoscowToSaintPetersburgForToday() throws Exception {
    App.createApp(null).start("127.0.0.1", 0).stop();
    var sql = """
      SELECT count(*)
      FROM flights
      WHERE origin_code = 'MOW'
        AND destination_code = 'LED'
        AND (departure_at AT TIME ZONE 'UTC')::date = (now() AT TIME ZONE 'UTC')::date
      """;

    try (var dataSource = Database.createDataSource();
        var connection = dataSource.getConnection();
        var statement = connection.prepareStatement(sql);
        var rows = statement.executeQuery()) {
      rows.next();
      assertThat(rows.getInt(1)).as("MOW to LED flights today").isBetween(2, 3);
    }
  }
}
