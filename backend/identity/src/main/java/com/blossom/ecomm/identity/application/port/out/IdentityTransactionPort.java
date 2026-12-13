package com.blossom.ecomm.identity.application.port.out;

import java.util.function.Supplier;

public interface IdentityTransactionPort {
  <T> T execute(Supplier<T> work);
}
