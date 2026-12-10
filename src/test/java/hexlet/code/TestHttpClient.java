package hexlet.code;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class TestHttpClient {

  public static HttpResponse<String> get(String path) throws Exception {
    return send(path, HttpRequest.newBuilder().GET());
  }

  public static HttpResponse<String> post(String path, String json) throws Exception {
    var builder =
        HttpRequest.newBuilder()
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json));
    return send(path, builder);
  }

  private static HttpResponse<String> send(String path, HttpRequest.Builder builder)
      throws Exception {
    var app = App.createApp(null).start("127.0.0.1", 0);
    try (var client = HttpClient.newHttpClient()) {
      var uri = URI.create("http://127.0.0.1:" + app.port() + path);
      return client.send(builder.uri(uri).build(), HttpResponse.BodyHandlers.ofString());
    } finally {
      app.stop();
    }
  }
}
