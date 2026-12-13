package com.blossom.ecomm.identity.application.dto;

import java.time.Duration;

public record AuthResult(
    String accessToken,
    Duration accessTokenTtl,
    String refreshToken,
    Duration refreshTokenTtl,
    UserView user) {}
