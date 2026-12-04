package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import io.sentry.okhttp.SentryOkHttpEventListener;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.Test;

public class OkHttpSmokeTest {
  @Test
  public void sendsRequestWithInstrumentedClient() throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("pong"));
      server.start();

      OkHttpClient client = new OkHttpClient.Builder().build();
      Call call = client.newCall(new Request.Builder().url(server.url("/ping")).build());
      assertTrue(client.eventListenerFactory().create(call) instanceof SentryOkHttpEventListener);
      try (Response response = call.execute()) {
        assertEquals(200, response.code());
        assertEquals("pong", response.body().string());
      }
      RecordedRequest request = server.takeRequest(5, TimeUnit.SECONDS);
      assertNotNull(request);
      assertEquals("/ping", request.getPath());
    }
  }
}
