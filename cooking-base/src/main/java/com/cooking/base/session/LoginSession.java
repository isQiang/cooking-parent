package com.cooking.base.session;

import java.io.Serializable;
import java.time.Instant;

public record LoginSession(Long userId, String username, Instant expiresAt) implements Serializable {
}
