package hexlet.code;

import static hexlet.code.TestHttpClient.get;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.javalin.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AppRoutingTest {

  @Test
  void healthReturnsOk() throws Exception {
    var response = get("/api/health");
    var json = assertThatJson(response.body());
    assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.getCode());
    json.node("status").isString().isEqualTo("ok");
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
    var json = assertThatJson(response.body());
    json.node("code").isString().isEqualTo("not_found");
    json.node("message").isString().isNotBlank();
  }
}
