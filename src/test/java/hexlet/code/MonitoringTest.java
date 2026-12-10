package hexlet.code;

import static org.assertj.core.api.Assertions.assertThat;

import io.sentry.SentryEvent;
import io.sentry.SentryOptions;
import io.sentry.protocol.Request;
import io.sentry.protocol.SentryException;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MonitoringTest {
  @Test
  void removesBookingDataAndCookies() throws Exception {
    var request = new Request();
    request.setData(
        """
        {
          "contact": {"email":"booking@example.test","phone":"79990001122"},
          "passengers": [{"firstName":"TestName","lastName":"TestFamily",
            "dateOfBirth":"1990-05-20","documentNumber":"DOC-12345"}]
        }
        """);
    request.setCookies("session=test-cookie");
    request.setHeaders(Map.of("Cookie", "session=header-cookie"));

    var event = new SentryEvent();
    event.setRequest(request);
    var filtered = Monitoring.sanitizeEvent(event);

    assertThat(filtered).isNotNull();
    var json = new StringWriter();
    new SentryOptions().getSerializer().serialize(filtered, json);
    assertThat(json.toString())
        .doesNotContain(
            "TestName",
            "TestFamily",
            "1990-05-20",
            "DOC-12345",
            "booking@example.test",
            "79990001122",
            "test-cookie",
            "header-cookie");
  }

  @Test
  void removesDatabaseCredentialsFromException() throws Exception {
    var failure = new SentryException();
    failure.setType("PSQLException");
    failure.setValue(
        "Connection failed: postgres://demo_user:demo_password@db.example.invalid/flights");

    var event = new SentryEvent();
    event.setExceptions(List.of(failure));

    var filtered = Monitoring.sanitizeEvent(event);
    var json = new StringWriter();
    new SentryOptions().getSerializer().serialize(filtered, json);

    assertThat(json.toString())
        .contains("PSQLException")
        .doesNotContain("demo_user", "demo_password", "db.example.invalid");
  }
}
