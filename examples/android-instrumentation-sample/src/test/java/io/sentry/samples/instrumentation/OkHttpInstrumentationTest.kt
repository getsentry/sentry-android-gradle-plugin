package io.sentry.samples.instrumentation

import android.app.Application
import com.google.common.truth.Truth.assertThat
import io.sentry.Sentry
import io.sentry.SentryOptions
import io.sentry.okhttp.SentryOkHttpEventListener
import io.sentry.transport.NoOpTransport
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class OkHttpInstrumentationTest {

  @Before
  fun setUp() {
    Sentry.close()
    Sentry.init { options ->
      options.dsn = "https://key@example.invalid/1"
      options.tracesSampleRate = 1.0
      options.setTransportFactory { _: SentryOptions, _ -> NoOpTransport.getInstance() }
    }
  }

  @After
  fun tearDown() {
    Sentry.close()
  }

  @Test
  fun `instrumented OkHttp client propagates trace headers and records http span`() {
    MockWebServer().use { server ->
      server.enqueue(MockResponse().setBody("pong"))
      server.start()

      val transaction = Sentry.startTransaction("okhttp-smoke", "test")
      Sentry.configureScope { scope -> scope.transaction = transaction }

      val client = OkHttpClient.Builder().build()
      val call = client.newCall(Request.Builder().url(server.url("/ping")).build())

      assertThat(client.eventListenerFactory.create(call))
        .isInstanceOf(SentryOkHttpEventListener::class.java)

      call.execute().use { response ->
        assertThat(response.code).isEqualTo(200)
        assertThat(response.body?.string()).isEqualTo("pong")
      }

      transaction.finish()

      val request = server.takeRequest(5, TimeUnit.SECONDS)
      assertThat(request).isNotNull()
      assertThat(request!!.path).isEqualTo("/ping")
      assertThat(request.getHeader("sentry-trace")).isNotNull()
      assertThat(request.getHeader("baggage")).isNotNull()

      val httpSpans = transaction.spans.filter { it.operation == "http.client" }
      assertThat(httpSpans).isNotEmpty()
    }
  }
}
