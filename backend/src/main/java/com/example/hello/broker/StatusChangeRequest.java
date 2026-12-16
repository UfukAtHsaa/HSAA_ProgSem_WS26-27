package com.example.hello.broker;

import jakarta.validation.constraints.NotNull;

/** Body für PATCH /api/orders/{id}: der gewünschte neue Status, z. B. {"status": "CANCELLED"}. */
public record StatusChangeRequest(@NotNull OrderStatus status) {
}
