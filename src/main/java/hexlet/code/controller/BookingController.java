package hexlet.code.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import hexlet.code.db.BookingRepository;
import hexlet.code.db.FlightRepository;
import hexlet.code.dto.BookingDto;
import hexlet.code.dto.CancelBookingRequest;
import hexlet.code.dto.CreateBookingRequest;
import hexlet.code.dto.ErrorDto;
import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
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
        validationError(
            ctx, "Each passenger requires firstName, lastName, dateOfBirth and documentNumber");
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

  public void show(Context ctx) throws SQLException {
    var code = ctx.pathParam("code");
    var booking = BookingRepository.find(dataSource, code, ctx.queryParam("lastName"));
    sendBooking(ctx, booking);
  }

  private void sendBooking(Context ctx, Optional<BookingDto> booking) {
    if (booking.isEmpty()) {
      var error = new ErrorDto("not_found", "Booking not found");
      ctx.status(404).contentType("application/json").result(gson.toJson(error));
      return;
    }
    ctx.status(200).contentType("application/json").result(gson.toJson(booking.get()));
  }

  public void cancel(Context ctx) throws SQLException {
    CancelBookingRequest request;
    try {
      var body = gson.fromJson(ctx.body(), JsonObject.class);
      if (body == null
          || !(body.get("lastName") instanceof JsonPrimitive name)
          || !name.isString()) {
        sendBooking(ctx, Optional.empty());
        return;
      }
      request = new CancelBookingRequest(name.getAsString());
    } catch (JsonParseException e) {
      sendBooking(ctx, Optional.empty());
      return;
    }

    var booking = BookingRepository.cancel(dataSource, ctx.pathParam("code"), request.lastName());
    sendBooking(ctx, booking);
  }

  private static boolean isMissing(String value) {
    return value == null || value.isEmpty();
  }

  private void validationError(Context ctx, String message) {
    var error = new ErrorDto("validation_error", message);
    ctx.status(400).contentType("application/json").result(gson.toJson(error));
  }
}
