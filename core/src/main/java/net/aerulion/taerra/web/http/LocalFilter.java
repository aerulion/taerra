package net.aerulion.taerra.web.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import net.aerulion.taerra.config.WebSettings;
import org.jetbrains.annotations.NotNull;

final class LocalFilter extends HttpFilter {

  private final transient @NotNull WebSettings web;

  LocalFilter(final @NotNull WebSettings web) {
    super();
    this.web = web;
  }

  @Override
  protected void doFilter(
      final @NotNull HttpServletRequest request,
      final @NotNull HttpServletResponse response,
      final @NotNull FilterChain chain)
      throws IOException, ServletException {
    if (Requests.local(request::getHeader, this.web.publicUrl())) {
      chain.doFilter(request, response);
    } else {
      response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }
  }
}
