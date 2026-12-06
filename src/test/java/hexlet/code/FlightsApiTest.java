package hexlet.code;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import hexlet.code.dto.ErrorDto;
import hexlet.code.dto.FlightDto;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class FlightsApiTest {

  private static final Gson GSON = new Gson();

  private static FlightDto[] readFlights(String body) {
    return GSON.fromJson(body, FlightDto[].class);
  }

  @Test
  void searchReturnsFlightsForRequestedRouteAndDate() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(200);

    var flights = readFlights(response.body());
    assertThat(flights).isNotEmpty();

    for (var flight : flights) {
      assertThat(flight.origin().code()).isEqualTo("MOW");
      assertThat(flight.destination().code()).isEqualTo("LED");
      assertThat(flight.departureAt()).startsWith(date + "T");
      assertThat(flight.seatsAvailable()).isGreaterThanOrEqualTo(1);
    }
  }

  @Test
  void searchWithoutDateReturnsValidationError() throws Exception {
    var response = TestHttpClient.get("/api/flights?origin=MOW&destination=LED");

    assertThat(response.statusCode()).isEqualTo(400);

    var error = GSON.fromJson(response.body(), ErrorDto.class);
    assertThat(error.code()).isEqualTo("validation_error");
    assertThatJson(response.body()).node("message").isString();
    assertThat(error.message()).isNotBlank();
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "abc"})
  void searchRejectsInvalidPassengerCount(String passengers) throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date
        + "&passengers=" + passengers;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(400);

    var error = GSON.fromJson(response.body(), ErrorDto.class);
    assertThat(error.code()).isEqualTo("validation_error");
    assertThatJson(response.body()).node("message").isString();
    assertThat(error.message()).isNotBlank();
  }

  @Test
  void searchReturnsEmptyListWhenOriginEqualsDestination() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=MOW&date=" + date;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(readFlights(response.body())).isEmpty();
  }

  @Test
  void searchFiltersFlightsByAvailableSeats() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date;

    var initial = TestHttpClient.get(path);
    assertThat(initial.statusCode()).isEqualTo(200);
    var flights = readFlights(initial.body());

    int maxSeats = 0;
    for (var flight : flights) {
      maxSeats = Math.max(maxSeats, flight.seatsAvailable());
    }
    assertThat(maxSeats).isPositive();

    var exact = TestHttpClient.get(path + "&passengers=" + maxSeats);
    assertThat(exact.statusCode()).isEqualTo(200);
    assertThat(readFlights(exact.body())).isNotEmpty();

    var tooMany = TestHttpClient.get(path + "&passengers=" + (maxSeats + 1));
    assertThat(tooMany.statusCode()).isEqualTo(200);
    assertThat(readFlights(tooMany.body())).isEmpty();  }

  @Test
  void getFlightByIdReturnsTheSameFlightAsSearch() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var search = TestHttpClient.get("/api/flights?origin=MOW&destination=LED&date=" + date);
    var flights = readFlights(search.body());
    assertThat(flights).isNotEmpty();
    var expectedFlight = flights[0];

    var response = TestHttpClient.get("/api/flights/" + expectedFlight.id());
    assertThat(response.statusCode()).isEqualTo(200);

    var actualFlight = GSON.fromJson(response.body(), FlightDto.class);
    assertThat(actualFlight).isEqualTo(expectedFlight);
  }

  @Test
  void getUnknownFlightReturnsNotFound() throws Exception {
    var response = TestHttpClient.get("/api/flights/NOPE");

    assertThat(response.statusCode()).isEqualTo(404);

    var error = GSON.fromJson(response.body(), ErrorDto.class);
    assertThat(error.code()).isEqualTo("not_found");
    assertThatJson(response.body()).node("message").isString();
    assertThat(error.message()).isNotBlank();
  }
}
