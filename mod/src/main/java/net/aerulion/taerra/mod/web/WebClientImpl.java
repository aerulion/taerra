package net.aerulion.taerra.mod.web;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.zip.GZIPInputStream;
import net.aerulion.taerra.fabric.TaerraFabric;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class WebClientImpl implements WebClient {

  private static final Logger LOGGER = LogUtils.getLogger();
  private static final Gson GSON = new Gson();
  private static final Duration TIMEOUT = Duration.ofSeconds(15);
  private static final long RETRY_MILLIS = 5_000;
  private static final int RETRIES = 3;
  private static final String COOKIE = "taerra_session=";
  private static final HttpResponse.BodyHandler<byte[]> BODY =
      info ->
          "gzip".equalsIgnoreCase(info.headers().firstValue("Content-Encoding").orElse(""))
              ? HttpResponse.BodySubscribers.mapping(
                  HttpResponse.BodySubscribers.ofByteArray(), WebClientImpl::gunzip)
              : HttpResponse.BodySubscribers.ofByteArray();

  private static final String USER_AGENT = "TAERRA/" + TaerraFabric.version() + " (Fabric)";

  private volatile String base;
  private volatile @Nullable String token;
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private final @NotNull Executor main;
  private final long retryMillis;
  private final Map<String, Integer> asked = new HashMap<>();
  private final Map<String, Integer> answered = new HashMap<>();
  private boolean closed;

  public WebClientImpl(final String base, final @Nullable String token) {
    this(base, token, task -> Minecraft.getInstance().execute(task), RETRY_MILLIS);
  }

  public WebClientImpl(
      final String base,
      final @Nullable String token,
      final @NotNull Executor main,
      final long retryMillis) {
    this.base = base;
    this.token = token;
    this.main = main;
    this.retryMillis = retryMillis;
  }

  static byte[] gunzip(final byte @NotNull [] body) {
    try (final @NotNull GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(body))) {
      return in.readAllBytes();
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public String base() {
    return this.base;
  }

  @Override
  public void move(final String base, final @Nullable String token) {
    this.base = base;
    this.token = token;
  }

  @Override
  public CompletableFuture<HttpResponse<byte[]>> get(
      final String path, final @Nullable String etag) {
    final HttpRequest.Builder request = request(path);
    if (etag != null) {
      request.header("If-None-Match", etag);
    }
    return this.http.sendAsync(request.build(), BODY);
  }

  @Override
  public <T> void json(
      final String path, final @NotNull Type type, final @NotNull Consumer<@Nullable T> then) {
    load(path, type, then, this.asked.merge(path, 1, Integer::sum), RETRIES);
  }

  private <T> void load(
      final String path,
      final @NotNull Type type,
      final @NotNull Consumer<@Nullable T> then,
      final int request,
      final int retries) {
    get(path, null)
        .thenApply(response -> {
          final int status = response.statusCode();
          if (status == 200) {
            final T value =
                GSON.fromJson(new String(response.body(), StandardCharsets.UTF_8), type);
            return new Answer<>(status, value);
          }
          return new Answer<T>(status, null);
        })
        .exceptionally(error -> {
          LOGGER.warn("TAERRA: {} failed: {}", path, error.toString());
          return new Answer<>(0, null);
        })
        .thenAccept(answer -> execute(() -> answered(path, type, then, request, retries, answer)));
  }

  private <T> void answered(
      final String path,
      final @NotNull Type type,
      final @NotNull Consumer<@Nullable T> then,
      final int request,
      final int retries,
      final @NotNull Answer<T> answer) {
    if (this.answered.getOrDefault(path, 0) > request) {
      return;
    }
    if (answer.status() == 200 || answer.status() == 204) {
      this.answered.put(path, request);
      then.accept(answer.value());
      return;
    }
    if (answer.status() != 0) {
      LOGGER.warn("TAERRA: {} answered {}", path, answer.status());
    }
    if (answer.status() / 100 != 4 && retries > 0 && this.asked.get(path) == request) {
      CompletableFuture.delayedExecutor(this.retryMillis, TimeUnit.MILLISECONDS)
          .execute(() -> execute(() -> load(path, type, then, request, retries - 1)));
    }
  }

  @Override
  public void send(
      final String method,
      final String path,
      final @Nullable Object body,
      final @NotNull IntConsumer then) {
    final HttpRequest request =
        request(path)
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
            .build();
    this.http
        .sendAsync(request, HttpResponse.BodyHandlers.discarding())
        .handle((response, error) -> error == null ? response.statusCode() : 0)
        .thenAccept(status -> execute(() -> then.accept(status)));
  }

  @Override
  public void request(
      final String method,
      final String path,
      final @Nullable Object body,
      final @NotNull BiConsumer<Integer, @Nullable String> then) {
    final HttpRequest request =
        request(path)
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
            .build();
    this.http
        .sendAsync(request, BODY)
        .handle((response, error) ->
            error == null
                ? new Object[] {
                  response.statusCode(), new String(response.body(), StandardCharsets.UTF_8)
                }
                : new Object[] {0, null})
        .thenAccept(result -> execute(() -> then.accept((Integer) result[0], (String) result[1])));
  }

  @Override
  public CompletableFuture<WebSocket> socket(final WebSocket.Listener listener) {
    final WebSocket.Builder builder =
        this.http.newWebSocketBuilder().header("User-Agent", USER_AGENT);
    if (this.token != null) {
      builder.header("Cookie", COOKIE + this.token);
    }
    return builder
        .connectTimeout(TIMEOUT)
        .buildAsync(URI.create(this.base.replaceFirst("^http", "ws") + "/ws"), listener);
  }

  @Override
  public void execute(final @NotNull Runnable task) {
    this.main.execute(() -> {
      if (!this.closed) {
        task.run();
      }
    });
  }

  @Override
  public void close() {
    this.closed = true;
    this.http.shutdownNow();
  }

  private HttpRequest.Builder request(final String path) {
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create(this.base + path))
            .timeout(TIMEOUT)
            .header("Accept-Encoding", "gzip")
            .header("User-Agent", USER_AGENT);
    if (this.token != null) {
      request.header("Cookie", COOKIE + this.token);
    }
    return request;
  }

  private record Answer<T>(int status, @Nullable T value) {}
}
