package net.aerulion.taerra.mod.web;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class TestServer implements AutoCloseable {

  private final @NotNull HttpServer http;
  private final @NotNull BlockingQueue<CompletableFuture<Answer>> requests =
      new LinkedBlockingQueue<>();
  private final @NotNull BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
  private final @NotNull WebClient client;

  public TestServer() throws IOException {
    this.http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    this.http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    this.http.createContext(
        "/",
        exchange -> {
          final @NotNull CompletableFuture<Answer> request = new CompletableFuture<>();
          this.requests.add(request);
          final @NotNull Answer answer = request.join();
          exchange.sendResponseHeaders(answer.status(), answer.body().length);
          exchange.getResponseBody().write(answer.body());
          exchange.close();
        });
    this.http.start();
    this.client =
        new WebClientImpl(
            "http://127.0.0.1:" + this.http.getAddress().getPort(), null, this.tasks::add, 1);
  }

  public @NotNull WebClient client() {
    return this.client;
  }

  public @Nullable CompletableFuture<Answer> request() throws InterruptedException {
    return this.requests.poll(5, TimeUnit.SECONDS);
  }

  public boolean idle() throws InterruptedException {
    return this.requests.poll(200, TimeUnit.MILLISECONDS) == null;
  }

  public void runNext() throws InterruptedException {
    final @Nullable Runnable task = this.tasks.poll(5, TimeUnit.SECONDS);
    if (task == null) {
      throw new AssertionError("nothing came back");
    }
    task.run();
  }

  @Override
  public void close() {
    this.client.close();
    this.http.stop(0);
  }

  public record Answer(int status, byte @NotNull [] body) {}
}
