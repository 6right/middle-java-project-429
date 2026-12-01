package hexlet.code;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class TestHttpClient {

  public static HttpResponse<String> get(String path) throws Exception {
    var app = App.createApp().start("127.0.0.1", 0);
    try (var client = HttpClient.newHttpClient()) {
      var request =
          HttpRequest.newBuilder()
              .uri(URI.create("http://127.0.0.1:" + app.port() + path))
              .GET()
              .build();
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    } finally {
      app.stop();
    }
  }
}
