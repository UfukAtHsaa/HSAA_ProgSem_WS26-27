package com.example.hello.broker;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Die Storno-Regel steckt in der Entity. Darum lässt sie sich ganz ohne Spring testen. */
class OrderTests {

	private final Order order = new Order("SAP", 2, new BigDecimal("231.40"), 1L);

	@Test
	void newOrderIsOpen() {
		assertThat(order.getStatus()).isEqualTo(OrderStatus.OPEN);
	}

	@Test
	void openOrderCanBeCancelled() {
		order.cancel();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
	}

	@Test
	void executedOrderCannotBeCancelled() {
		order.execute();

		assertThatThrownBy(order::cancel)
			.isInstanceOf(ConflictException.class)
			.hasMessageContaining("ausgeführt");
		assertThat(order.getStatus()).isEqualTo(OrderStatus.EXECUTED);
	}

	@Test
	void cancelledOrderCannotBeCancelledTwice() {
		order.cancel();

		assertThatThrownBy(order::cancel).isInstanceOf(ConflictException.class);
	}

	@Test
	void totalIsPriceTimesQuantity() {
		assertThat(order.total()).isEqualByComparingTo("462.80");
	}
}
