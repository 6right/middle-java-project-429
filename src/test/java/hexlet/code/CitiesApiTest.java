package hexlet.code;

import static hexlet.code.TestHttpClient.get;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

public class CitiesApiTest {
  private static final Gson GSON = new Gson();

  @Test
  void citiesReturnDirectoryWithMoscowAndSaintPetersburgFirst() throws Exception {
    var response = get("/api/cities");
    assertThat(response.statusCode()).isEqualTo(200);
    var cities = GSON.fromJson(response.body(), City[].class);
    var moscow = new City("MOW", "Москва", "Россия");
    var saintPetersburg = new City("LED", "Санкт-Петербург", "Россия");

    assertThat(cities).startsWith(moscow, saintPetersburg);
    assertThat(cities).containsExactlyInAnyOrder(
        moscow,
        saintPetersburg,
        new City("AER", "Сочи", "Россия"),
        new City("KZN", "Казань", "Россия"),
        new City("SVX", "Екатеринбург", "Россия"),
        new City("OVB", "Новосибирск", "Россия"),
        new City("KGD", "Калининград", "Россия"));
  }
}
