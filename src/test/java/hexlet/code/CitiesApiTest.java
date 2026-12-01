package hexlet.code;

import static hexlet.code.TestHttpClient.get;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class CitiesApiTest {
  @Test
  void citiesReturnDirectoryWithMoscowAndSaintPetersburgFirst() throws Exception {
    var response = get("/api/cities");
    assertThat(response.statusCode()).isEqualTo(200);

    var json = assertThatJson(response.body());
    json.node("[0].code").isString().isEqualTo("MOW");
    json.node("[1].code").isString().isEqualTo("LED");

    json.when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_FIELDS)
        .isEqualTo("""
          [
            {"code":"MOW","name":"Москва","country":"Россия"},
            {"code":"LED","name":"Санкт-Петербург","country":"Россия"},
            {"code":"AER","name":"Сочи","country":"Россия"},
            {"code":"KZN","name":"Казань","country":"Россия"},
            {"code":"SVX","name":"Екатеринбург","country":"Россия"},
            {"code":"OVB","name":"Новосибирск","country":"Россия"},
            {"code":"KGD","name":"Калининград","country":"Россия"}
          ]
          """);
  }
}
