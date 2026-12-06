package hexlet.code.controller;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import hexlet.code.db.BookingRepository;
import hexlet.code.db.FlightRepository;
import hexlet.code.dto.CreateBookingRequest;
import hexlet.code.dto.ErrorDto;
import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.sql.DataSource;

public class BookingController {
  private final DataSource dataSource;
  private final Gson gson;

  public BookingController(DataSource dataSource, Gson gson) {
    this.dataSource = dataSource;
    this.gson = gson;
  }

  public void create(Context ctx) throws SQLException {
    CreateBookingRequest request;
    try {
      request = gson.fromJson(ctx.body(), CreateBookingRequest.class);
    } catch (JsonParseException e) {
      validationError(ctx, "Invalid JSON");
      return;
    }

    if (request == null || request.passengers() == null || request.passengers().isEmpty()) {
      validationError(ctx, "At least one passenger is required");
      return;
    }

    if (isMissing(request.flightId())) {
      validationError(ctx, "flightId is required");
      return;
    }

    var contact = request.contact();
    if (contact == null || isMissing(contact.email()) || isMissing(contact.phone())) {
      validationError(ctx, "Contact email and phone are required");
      return;
    }

    for (var passenger : request.passengers()) {
      if (passenger == null
          || isMissing(passenger.firstName())
          || isMissing(passenger.lastName())
          || isMissing(passenger.dateOfBirth())
          || isMissing(passenger.documentNumber())) {
        validationError(ctx, "Each passenger requires firstName, lastName, dateOfBirth and documentNumber");
        return;
      }

      try {
        LocalDate.parse(passenger.dateOfBirth());
      } catch (DateTimeParseException e) {
        validationError(ctx, "dateOfBirth must be a valid date, for example 1995-05-20");
        return;
      }
    }

    var flight = FlightRepository.findById(dataSource, request.flightId());
    if (flight.isEmpty()) {
      validationError(ctx, "Flight not found");
      return;
    }

    var booking = BookingRepository.create(dataSource, flight.get(), request);
    ctx.status(201).contentType("application/json").result(gson.toJson(booking));
  }

  private static boolean isMissing(String value) {
    return value == null || value.isEmpty();
  }

  private void validationError(Context ctx, String message) {
    var error = new ErrorDto("validation_error", message);
    ctx.status(400).contentType("application/json").result(gson.toJson(error));
  }
}