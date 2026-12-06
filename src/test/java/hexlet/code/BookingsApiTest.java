package hexlet.code;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import hexlet.code.dto.BookingDto;
import hexlet.code.dto.ContactDto;
import hexlet.code.dto.CreateBookingRequest;
import hexlet.code.dto.ErrorDto;
import hexlet.code.dto.FlightDto;
import hexlet.code.dto.MoneyDto;
import hexlet.code.dto.PassengerDto;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class BookingsApiTest {
  private static final Gson GSON = new Gson();
  private FlightDto flight;
  private JsonObject request;

  @BeforeEach
  void prepareBooking() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var search = TestHttpClient.get("/api/flights?origin=MOW&destination=LED&date=" + date);
    assertThat(search.statusCode()).isEqualTo(200);

    var flights = GSON.fromJson(search.body(), FlightDto[].class);
    assertThat(flights).as("flights available for the test").isNotEmpty();
    flight = flights[0];

    request = JsonParser.parseString("""
        {
          "contact": {"email": "anna@example.com", "phone": "123"},
          "passengers": [
            {"firstName": "Anna", "lastName": "Petrova", "dateOfBirth": "1995-05-20", "documentNumber": "1"}
          ]
        }
        """).getAsJsonObject();
    request = GSON.toJsonTree(bookingFor(1)).getAsJsonObject();  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void createsBookingForPassengers(int passengerCount) throws Exception {
    var sent = bookingFor(passengerCount);
    var price = flight.price();
    var expectedPrice = new MoneyDto(price.amount() * passengerCount, price.currency());

    var start = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    var booking = createBooking(sent);

    assertThat(booking.code()).matches("[A-Z0-9]{6}");
    assertThat(booking.status()).isEqualTo("confirmed");
    assertThat(booking.flight()).isEqualTo(flight);
    assertThat(booking.contact()).isEqualTo(sent.contact());
    assertThat(booking.passengers()).containsExactlyInAnyOrderElementsOf(sent.passengers());
    assertThat(booking.totalPrice()).isEqualTo(expectedPrice);
    assertThat(Instant.parse(booking.createdAt())).isBetween(start, Instant.now());
  }

  @Test
  void createsDifferentCodesForTwoBookings() throws Exception {
    var sent = bookingFor(1);
    var first = createBooking(sent);
    var second = createBooking(sent);

    assertThat(first.code()).isNotEqualTo(second.code());
  }

  @Test
  void rejectsEmptyPassengerList() throws Exception {
    request.getAsJsonArray("passengers").remove(0);
    assertValidationError();
  }

  @ParameterizedTest
  @ValueSource(strings = {"contact", "passengers"})
  void rejectsMissingBookingField(String field) throws Exception {
    request.remove(field);
    assertValidationError();
  }

  @Test
  void rejectsMissingOrEmptyFlightId() throws Exception {
    assertMissingAndEmptyAreRejected(request, "flightId");
  }

  @ParameterizedTest
  @ValueSource(strings = {"email", "phone"})
  void rejectsMissingOrEmptyContactField(String field) throws Exception {
    assertMissingAndEmptyAreRejected(request.getAsJsonObject("contact"), field);
  }

  @ParameterizedTest
  @ValueSource(strings = {"firstName", "lastName", "dateOfBirth", "documentNumber"})
  void rejectsMissingOrEmptyPassengerField(String field) throws Exception {
    var passenger = request.getAsJsonArray("passengers").get(0).getAsJsonObject();
    assertMissingAndEmptyAreRejected(passenger, field);
  }

  @Test
  void rejectsInvalidDateOfBirth() throws Exception {
    var passenger = request.getAsJsonArray("passengers").get(0).getAsJsonObject();
    passenger.addProperty("dateOfBirth", "yesterday");
    assertValidationError();
  }

  @Test
  void rejectsUnknownFlight() throws Exception {
    request.addProperty("flightId", "NOPE");
    assertValidationError();
  }

  private HttpResponse<String> postBooking() throws Exception {
    return TestHttpClient.post("/api/bookings", request.toString());
  }

  private BookingDto createBooking(CreateBookingRequest bookingRequest) throws Exception {
    var response = TestHttpClient.post("/api/bookings", GSON.toJson(bookingRequest));
    assertThat(response.statusCode()).as("POST /api/bookings: %s", response.body()).isEqualTo(201);
    return GSON.fromJson(response.body(), BookingDto.class);
  }

  private void assertValidationError() throws Exception {
    var response = postBooking();
    assertThat(response.statusCode()).as("POST /api/bookings: %s", response.body()).isEqualTo(400);

    var error = GSON.fromJson(response.body(), ErrorDto.class);
    assertThat(error.code()).isEqualTo("validation_error");
    assertThatJson(response.body()).node("message").isString();
    assertThat(error.message()).isNotBlank();
  }

  private void assertMissingAndEmptyAreRejected(JsonObject object, String field) throws Exception {
    object.remove(field);
    assertValidationError();

    object.addProperty(field, "");
    assertValidationError();
  }

  private CreateBookingRequest bookingFor(int passengerCount) {
    var contact = new ContactDto("anna@example.com", "123");
    var passengers = new ArrayList<PassengerDto>();
    passengers.add(new PassengerDto("Anna", "Petrova", "1995-05-20", "1"));

    if (passengerCount == 2) {
      passengers.add(new PassengerDto("Ivan", "Petrov", "1992-03-10", "2"));
    }

    return new CreateBookingRequest(flight.id(), contact, List.copyOf(passengers));
  }
}