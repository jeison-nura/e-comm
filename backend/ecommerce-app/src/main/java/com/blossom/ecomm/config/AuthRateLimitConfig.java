package com.blossom.ecomm.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Fixed-window limit per client IP on the endpoints that accept credentials. */
// Known limit: counters live in this instance's memory; use a shared store when running several.
@Configuration
public class AuthRateLimitConfig implements WebMvcConfigurer {

  private final Limiter limiter;

  public AuthRateLimitConfig(
      @Value("${app.auth.rate-limit.attempts}") int attempts,
      @Value("${app.auth.rate-limit.window}") Duration window) {
    this.limiter = new Limiter(attempts, window, Clock.systemUTC());
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    // Registered through MVC path matching, so it cannot be bypassed with an encoded URL.
    registry.addInterceptor(limiter).addPathPatterns("/api/auth/login", "/api/auth/register");
  }

  static class Limiter implements HandlerInterceptor {

    private final int attempts;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Integer> counts = new HashMap<>();
    private long currentWindow;

    Limiter(int attempts, Duration window, Clock clock) {
      this.attempts = attempts;
      this.windowMillis = window.toMillis();
      this.clock = clock;
    }

    @Override
    public boolean preHandle(
        HttpServletRequest request, HttpServletResponse response, Object handler)
        throws IOException {
      if (!HttpMethod.POST.matches(request.getMethod()) || allow(request.getRemoteAddr())) {
        return true;
      }
      response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
      response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(windowMillis / 1000));
      response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
      response
          .getWriter()
          .write("{\"title\":\"Too Many Requests\",\"status\":429,\"detail\":\"Try again later\"}");
      return false;
    }

    private synchronized boolean allow(String client) {
      long window = clock.millis() / windowMillis;
      if (window != currentWindow) {
        currentWindow = window;
        counts.clear();
      }
      return counts.merge(client, 1, Integer::sum) <= attempts;
    }
  }
}
