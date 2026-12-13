package com.blossom.ecomm.identity.presentation.response;

import com.blossom.ecomm.identity.application.dto.UserView;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserView user) {}
