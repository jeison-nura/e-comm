package com.blossom.ecomm.identity.application.port.in;

import com.blossom.ecomm.identity.application.dto.AuthResult;
import com.blossom.ecomm.identity.application.dto.UserView;

public interface AuthenticationUseCase {

  /** Public registration: always creates a CUSTOMER. */
  UserView register(String name, String email, String password);

  AuthResult login(String email, String password);

  AuthResult refresh(String refreshToken);

  void logout(String refreshToken);

  /** Creates the initial ADMIN if the email is not registered yet. Never exposed over HTTP. */
  void provisionAdmin(String name, String email, String password);
}
