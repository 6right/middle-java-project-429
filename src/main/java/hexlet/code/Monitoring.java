package hexlet.code;

import io.sentry.Sentry;
import io.sentry.SentryEvent;
import io.sentry.SentryOptions;

class Monitoring {
  static void init(String dsn) {
    if (dsn == null || dsn.isBlank()) {
      return;
    }

    Sentry.init(
        options -> {
          options.setDsn(dsn);
          options.setSendDefaultPii(false);
          options.setMaxRequestBodySize(SentryOptions.RequestSize.NONE);
          options.setTracesSampleRate(0.0);
          options.setBeforeSend((event, hint) -> sanitizeEvent(event));
        });
  }

  static SentryEvent sanitizeEvent(SentryEvent event) {
    event.setRequest(null);

    var exceptions = event.getExceptions();
    if (exceptions != null) {
      for (var exception : exceptions) {
        exception.setValue(null);
      }
    }

    return event;
  }
}
