package com.tienda.domain.port;

import com.tienda.domain.model.User;

public interface TokenProvider {
    String generate(User user);
}
