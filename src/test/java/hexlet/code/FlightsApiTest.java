package hexlet.code;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.JsonParser;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class FlightsApiTest {
  @Test
  void searchReturnsFlightsForRequestedRouteAndDate() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(200);

    var flights = JsonParser.parseString(response.body()).getAsJsonArray();
    assertThat(flights.size()).isPositive();

    for (var item : flights) {
      var flight = item.getAsJsonObject();
      assertThat(flight.getAsJsonObject("origin").get("code").getAsString()).isEqualTo("MOW");
      assertThat(flight.getAsJsonObject("destination").get("code").getAsString()).isEqualTo("LED");
      assertThat(flight.get("departureAt").getAsString()).startsWith(date + "T");
      assertThat(flight.get("seatsAvailable").getAsInt()).isGreaterThanOrEqualTo(1);
    }
  }

  @Test
  void searchWithoutDateReturnsValidationError() throws Exception {
    var response = TestHttpClient.get("/api/flights?origin=MOW&destination=LED");

    assertThat(response.statusCode()).isEqualTo(400);

    var json = assertThatJson(response.body());
    json.node("code").isString().isEqualTo("validation_error");
    json.node("message").isString().isNotBlank();
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "abc"})
  void searchRejectsInvalidPassengerCount(String passengers) throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date
        + "&passengers=" + passengers;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(400);

    var json = assertThatJson(response.body());
    json.node("code").isString().isEqualTo("validation_error");
    json.node("message").isString().isNotBlank();
  }

  @Test
  void searchReturnsEmptyListWhenOriginEqualsDestination() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=MOW&date=" + date;
    var response = TestHttpClient.get(path);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThatJson(response.body()).isArray().isEmpty();
  }

  @Test
  void searchFiltersFlightsByAvailableSeats() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var path = "/api/flights?origin=MOW&destination=LED&date=" + date;

    var initial = TestHttpClient.get(path);
    assertThat(initial.statusCode()).isEqualTo(200);
    var flights = JsonParser.parseString(initial.body()).getAsJsonArray();

    int maxSeats = 0;
    for (var item : flights) {
      int seats = item.getAsJsonObject().get("seatsAvailable").getAsInt();
      maxSeats = Math.max(maxSeats, seats);
    }
    assertThat(maxSeats).isPositive();

    var exact = TestHttpClient.get(path + "&passengers=" + maxSeats);
    assertThat(exact.statusCode()).isEqualTo(200);
    assertThatJson(exact.body()).isArray().isNotEmpty();

    var tooMany = TestHttpClient.get(path + "&passengers=" + (maxSeats + 1));
    assertThat(tooMany.statusCode()).isEqualTo(200);
    assertThatJson(tooMany.body()).isArray().isEmpty();
  }

  @Test
  void getFlightByIdReturnsTheSameFlightAsSearch() throws Exception {
    var date = LocalDate.now(ZoneOffset.UTC).plusDays(2);
    var search = TestHttpClient.get("/api/flights?origin=MOW&destination=LED&date=" + date);
    assertThat(search.statusCode()).isEqualTo(200);

    var flights = JsonParser.parseString(search.body()).getAsJsonArray();
    assertThat(flights.size()).isPositive();
    var expectedFlight = flights.get(0).getAsJsonObject();
    var id = expectedFlight.get("id").getAsString();

    var response = TestHttpClient.get("/api/flights/" + id);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(JsonParser.parseString(response.body())).isEqualTo(expectedFlight);
  }

  @Test
  void getUnknownFlightReturnsNotFound() throws Exception {
    var response = TestHttpClient.get("/api/flights/NOPE");

    assertThat(response.statusCode()).isEqualTo(404);

    var json = assertThatJson(response.body());
    json.node("code").isString().isEqualTo("not_found");
    json.node("message").isString().isNotBlank();
  }
}
