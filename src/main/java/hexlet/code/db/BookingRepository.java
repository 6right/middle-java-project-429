package hexlet.code.db;

import hexlet.code.dto.BookingDto;
import hexlet.code.dto.ContactDto;
import hexlet.code.dto.CreateBookingRequest;
import hexlet.code.dto.FlightDto;
import hexlet.code.dto.MoneyDto;
import hexlet.code.dto.PassengerDto;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.sql.DataSource;

public class BookingRepository {
  private static final String CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
  private static final int CODE_LENGTH = 6;
  private static final int MAX_CODE_ATTEMPTS = 10;
  private static final SecureRandom RANDOM = new SecureRandom();

  private static final String INSERT_BOOKING =
      """
      INSERT INTO bookings (code, flight_id, total_price_rub, contact_email, contact_phone)
      VALUES (?, ?, ?, ?, ?)
      ON CONFLICT (code) DO NOTHING
      RETURNING created_at
      """;

  private static final String INSERT_PASSENGER =
      """
    INSERT INTO passengers (booking_code, first_name, last_name, date_of_birth, document_number)
    VALUES (?, ?, ?, ?, ?)
    """;

  private static final String BY_CODE_AND_LAST_NAME =
      """
    WHERE b.code = ?
      AND EXISTS (
        SELECT 1 FROM passengers p
        WHERE p.booking_code = b.code
          AND lower(trim(p.last_name)) = lower(trim(?))
      )
    """;

  private static final String FIND_BOOKING = "SELECT b.* FROM bookings b " + BY_CODE_AND_LAST_NAME;

  private static final String CANCEL_BOOKING =
      "UPDATE bookings AS b SET status = 'cancelled' " + BY_CODE_AND_LAST_NAME + " RETURNING b.*";

  public static BookingDto create(
      DataSource dataSource, FlightDto flight, CreateBookingRequest request) throws SQLException {
    try (var connection = dataSource.getConnection()) {
      connection.setAutoCommit(false);

      try {
        var booking = insertBooking(connection, flight, request);
        insertPassengers(connection, booking.code(), request.passengers());
        connection.commit();
        return booking;
      } catch (SQLException | RuntimeException e) {
        connection.rollback();
        throw e;
      }
    }
  }

  public static Optional<BookingDto> find(DataSource dataSource, String code, String lastName)
      throws SQLException {
    return executeBookingQuery(dataSource, FIND_BOOKING, code, lastName);
  }

  public static Optional<BookingDto> cancel(DataSource dataSource, String code, String lastName)
      throws SQLException {
    return executeBookingQuery(dataSource, CANCEL_BOOKING, code, lastName);
  }

  private static Optional<BookingDto> executeBookingQuery(
      DataSource dataSource, String sql, String code, String lastName) throws SQLException {
    if (lastName == null || lastName.isBlank()) {
      return Optional.empty();
    }

    try (var connection = dataSource.getConnection();
        var statement = connection.prepareStatement(sql)) {
      statement.setString(1, code.toUpperCase(Locale.ROOT));
      statement.setString(2, lastName);

      try (var rows = statement.executeQuery()) {
        if (rows.next()) {
          return Optional.of(readBooking(connection, rows));
        }
        return Optional.empty();
      }
    }
  }

  private static String generateCode() {
    var code = new StringBuilder(CODE_LENGTH);

    for (int i = 0; i < CODE_LENGTH; i++) {
      int index = RANDOM.nextInt(CODE_ALPHABET.length());
      code.append(CODE_ALPHABET.charAt(index));
    }

    return code.toString();
  }

  private static BookingDto insertBooking(
      Connection connection, FlightDto flight, CreateBookingRequest request) throws SQLException {
    var price = flight.price();
    var total = new MoneyDto(price.amount() * request.passengers().size(), price.currency());

    for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
      var code = generateCode();
      var createdAt = tryInsertBooking(connection, code, request, total.amount());

      if (createdAt.isEmpty()) {
        continue;
      }

      return new BookingDto(
          code,
          "confirmed",
          flight,
          request.passengers(),
          request.contact(),
          total,
          createdAt.get().toString());
    }

    throw new SQLException("Could not generate a unique booking code");
  }

  private static Optional<Instant> tryInsertBooking(
      Connection connection, String code, CreateBookingRequest request, long totalRub)
      throws SQLException {
    try (var statement = connection.prepareStatement(INSERT_BOOKING)) {
      statement.setString(1, code);
      statement.setString(2, request.flightId());
      statement.setLong(3, totalRub);
      statement.setString(4, request.contact().email());
      statement.setString(5, request.contact().phone());

      try (var rows = statement.executeQuery()) {
        if (rows.next()) {
          var createdAt = rows.getObject("created_at", OffsetDateTime.class);
          return Optional.of(createdAt.toInstant());
        }
        return Optional.empty();
      }
    }
  }

  private static void insertPassengers(
      Connection connection, String bookingCode, List<PassengerDto> passengers)
      throws SQLException {
    try (var statement = connection.prepareStatement(INSERT_PASSENGER)) {
      for (var passenger : passengers) {
        statement.setString(1, bookingCode);
        statement.setString(2, passenger.firstName());
        statement.setString(3, passenger.lastName());
        statement.setObject(4, LocalDate.parse(passenger.dateOfBirth()));
        statement.setString(5, passenger.documentNumber());
        statement.executeUpdate();
      }
    }
  }

  private static List<PassengerDto> findPassengers(Connection connection, String bookingCode)
      throws SQLException {
    var sql =
        """
      SELECT first_name, last_name, date_of_birth, document_number
      FROM passengers
      WHERE booking_code = ?
      ORDER BY id
      """;
    var passengers = new ArrayList<PassengerDto>();

    try (var statement = connection.prepareStatement(sql)) {
      statement.setString(1, bookingCode);
      try (var rows = statement.executeQuery()) {
        while (rows.next()) {
          passengers.add(
              new PassengerDto(
                  rows.getString("first_name"),
                  rows.getString("last_name"),
                  rows.getObject("date_of_birth", LocalDate.class).toString(),
                  rows.getString("document_number")));
        }
      }
    }
    return passengers;
  }

  private static BookingDto readBooking(Connection connection, ResultSet row) throws SQLException {
    var code = row.getString("code");
    var flight =
        FlightRepository.findById(connection, row.getString("flight_id"))
            .orElseThrow(() -> new SQLException("Booking references a missing flight"));
    var passengers = findPassengers(connection, code);
    var contact = new ContactDto(row.getString("contact_email"), row.getString("contact_phone"));
    var total = new MoneyDto(row.getLong("total_price_rub"), "RUB");
    var createdAt = row.getObject("created_at", OffsetDateTime.class).toInstant();

    return new BookingDto(
        code, row.getString("status"), flight, passengers, contact, total, createdAt.toString());
  }
}
