package hexlet.code.db;

import hexlet.code.Airline;
import hexlet.code.City;
import hexlet.code.dto.FlightDto;
import hexlet.code.dto.MoneyDto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public class FlightRepository {
  private static final String SELECT_FLIGHTS =
      """
      SELECT f.id, f.flight_number, f.departure_at, f.arrival_at,
             f.price_rub, f.seats_available,
             a.code AS airline_code, a.name AS airline_name,
             origin.code AS origin_code, origin.name AS origin_name,
             origin.country AS origin_country,
             destination.code AS destination_code, destination.name AS destination_name,
             destination.country AS destination_country
      FROM flights f
      JOIN airlines a ON a.code = f.airline_code
      JOIN cities origin ON origin.code = f.origin_code
      JOIN cities destination ON destination.code = f.destination_code
      """;

  private static final String SEARCH_SQL =
      SELECT_FLIGHTS
          + """
      WHERE f.origin_code = ?
        AND f.destination_code = ?
        AND f.departure_at >= ?
        AND f.departure_at < ?
        AND f.seats_available >= ?
      ORDER BY f.departure_at, f.id
      """;

  private static void bindSearchParameters(
      PreparedStatement statement,
      String origin,
      String destination,
      LocalDate date,
      int passengers)
      throws SQLException {
    var start = date.atStartOfDay().atOffset(ZoneOffset.UTC);
    var end = start.plusDays(1);

    statement.setString(1, origin);
    statement.setString(2, destination);
    statement.setObject(3, start);
    statement.setObject(4, end);
    statement.setInt(5, passengers);
  }

  private static FlightDto readFlight(ResultSet row) throws SQLException {
    var departure = row.getObject("departure_at", OffsetDateTime.class).toInstant();
    var arrival = row.getObject("arrival_at", OffsetDateTime.class).toInstant();
    var durationMinutes = Duration.between(departure, arrival).toMinutes();

    var price = new MoneyDto(row.getLong("price_rub"), "RUB");
    var airline = new Airline(row.getString("airline_code"), row.getString("airline_name"));
    var origin =
        new City(
            row.getString("origin_code"),
            row.getString("origin_name"),
            row.getString("origin_country"));
    var destination =
        new City(
            row.getString("destination_code"),
            row.getString("destination_name"),
            row.getString("destination_country"));

    return new FlightDto(
        row.getString("id"),
        row.getString("flight_number"),
        airline,
        origin,
        destination,
        departure.toString(),
        arrival.toString(),
        durationMinutes,
        price,
        row.getInt("seats_available"));
  }

  public static List<FlightDto> search(
      DataSource dataSource, String origin, String destination, LocalDate date, int passengers)
      throws SQLException {
    var flights = new ArrayList<FlightDto>();

    try (var connection = dataSource.getConnection();
        var statement = connection.prepareStatement(SEARCH_SQL)) {
      bindSearchParameters(statement, origin, destination, date, passengers);

      try (var rows = statement.executeQuery()) {
        while (rows.next()) {
          flights.add(readFlight(rows));
        }
      }
    }

    return flights;
  }

  public static Optional<FlightDto> findById(DataSource dataSource, String id) throws SQLException {
    try (var connection = dataSource.getConnection()) {
      return findById(connection, id);
    }
  }

  static Optional<FlightDto> findById(Connection connection, String id) throws SQLException {
    var sql = SELECT_FLIGHTS + " WHERE f.id = ?";
    try (var statement = connection.prepareStatement(sql)) {
      statement.setString(1, id);
      try (var rows = statement.executeQuery()) {
        if (rows.next()) {
          return Optional.of(readFlight(rows));
        }
        return Optional.empty();
      }
    }
  }
}
