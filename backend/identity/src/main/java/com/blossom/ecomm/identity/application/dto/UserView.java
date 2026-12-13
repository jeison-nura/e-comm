package com.blossom.ecomm.identity.application.dto;

import com.blossom.ecomm.identity.domain.model.User;
import java.util.UUID;

public record UserView(UUID id, String name, String email, String role) {
  public static UserView from(User user) {
    return new UserView(user.id(), user.name(), user.email(), user.role().name());
  }
}
