package com.blossom.ecomm.identity.infrastructure.adapter;

import com.blossom.ecomm.identity.application.port.in.AuthenticationUseCase;
import com.blossom.ecomm.identity.application.port.out.IdentityTransactionPort;
import com.blossom.ecomm.identity.application.port.out.PasswordHasherPort;
import com.blossom.ecomm.identity.application.port.out.RefreshSessionRepositoryPort;
import com.blossom.ecomm.identity.application.port.out.TokenPort;
import com.blossom.ecomm.identity.application.port.out.UserRepositoryPort;
import com.blossom.ecomm.identity.application.usecase.AuthenticationService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.function.Supplier;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class IdentityConfiguration {

  @Bean
  PasswordHasherPort passwordHasher() {
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    return new PasswordHasherPort() {
      @Override
      public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
      }

      @Override
      public boolean matches(String rawPassword, String hash) {
        return encoder.matches(rawPassword, hash);
      }
    };
  }

  @Bean
  TokenPort tokenPort(
      @Value("${app.jwt.secret}") String secret, @Value("${app.jwt.issuer}") String issuer) {
    byte[] key = secret.getBytes(StandardCharsets.UTF_8);
    if (key.length < 32) {
      throw new IllegalStateException("app.jwt.secret (JWT_SECRET) must be at least 32 bytes");
    }
    return new JwtTokenAdapter(
        NimbusJwtEncoder.withSecretKey(new SecretKeySpec(key, "HmacSHA256")).build(),
        Clock.systemUTC(),
        issuer);
  }

  @Bean
  IdentityTransactionPort identityTransaction(PlatformTransactionManager manager) {
    TransactionTemplate template = new TransactionTemplate(manager);
    return new IdentityTransactionPort() {
      @Override
      public <T> T execute(Supplier<T> work) {
        return template.execute(status -> work.get());
      }
    };
  }

  @Bean
  AuthenticationUseCase authenticationUseCase(
      UserRepositoryPort users,
      RefreshSessionRepositoryPort sessions,
      PasswordHasherPort passwords,
      TokenPort tokens,
      IdentityTransactionPort transaction,
      @Value("${app.auth.access-token-ttl}") Duration accessTtl,
      @Value("${app.auth.refresh-token-ttl}") Duration refreshTtl) {
    return new AuthenticationService(
        users, sessions, passwords, tokens, transaction, Clock.systemUTC(), accessTtl, refreshTtl);
  }

  @Bean
  ApplicationRunner adminProvisioner(
      AuthenticationUseCase authentication,
      @Value("${app.admin.email:}") String email,
      @Value("${app.admin.password:}") String password,
      @Value("${app.admin.name}") String name) {
    return args -> {
      if (!email.isBlank() && !password.isBlank()) {
        authentication.provisionAdmin(name, email, password);
      }
    };
  }
}
