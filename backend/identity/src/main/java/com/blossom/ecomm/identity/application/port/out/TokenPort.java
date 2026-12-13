package com.blossom.ecomm.identity.application.port.out;

import com.blossom.ecomm.identity.domain.model.User;
import java.time.Duration;

public interface TokenPort {
  String issueAccessToken(User user, Duration ttl);

  /** Opaque, high-entropy random value. */
  String newRefreshToken();

  String hashRefreshToken(String refreshToken);
}
