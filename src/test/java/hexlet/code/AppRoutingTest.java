package hexlet.code;

import static hexlet.code.TestHttpClient.get;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.Gson;
import hexlet.code.dto.ErrorDto;
import hexlet.code.dto.HealthDto;
import io.javalin.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AppRoutingTest {

  private static final Gson GSON = new Gson();

  @Test
  void healthReturnsOkWithoutMonitoringDsn() throws Exception {
    var response = get("/api/health");
    assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.getCode());

    var health = GSON.fromJson(response.body(), HealthDto.class);
    assertThat(health.status()).isEqualTo("ok");
  }

  @Test
  void lookupReturnsFrontendPage() throws Exception {
    var response = get("/lookup");
    assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.getCode());

    try (var stream = App.class.getResourceAsStream("/static/index.html")) {
      assertNotNull(stream, "Frontend page index.html not found in resources/static directory");
      var expectedHtml = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      assertThat(response.body()).isEqualTo(expectedHtml);
    }
  }

  @Test
  void unknownApiReturnsNotFound() throws Exception {
    var response = get("/api/unknown");
    assertThat(response.statusCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());

    var error = GSON.fromJson(response.body(), ErrorDto.class);
    assertThat(error.code()).isEqualTo("not_found");
    assertThatJson(response.body()).node("message").isString();
    assertThat(error.message()).isNotBlank();
  }
}
