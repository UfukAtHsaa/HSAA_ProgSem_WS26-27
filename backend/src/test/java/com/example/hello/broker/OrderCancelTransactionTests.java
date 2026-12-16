package com.example.hello.broker;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.example.hello.security.AppUser;
import com.example.hello.security.AppUserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

/**
 * Was passiert, wenn der Storno mittendrin abstürzt? Gutschrift ist schon gebucht,
 * dann fällt die Datenbank beim Speichern der Order aus.
 *
 * Mit @Transactional am Service: alles zurückgerollt, Geld und Status wie vorher.
 * DEMO 6: @Transactional an OrderService.cancel auskommentieren -> dieser Test wird rot.
 * Die Kundin hat das Geld, die Order ist noch offen, sie kann noch einmal stornieren.
 *
 * Bewusst OHNE @Transactional an der Testklasse, sonst würde der Test selbst die
 * Transaktion liefern und den Fehler verdecken.
 */
@SpringBootTest
class OrderCancelTransactionTests {

	private static final String ANNA = "anna@example.org";

	/** Ein Spy ist das echte Repository, bei dem wir einzelne Aufrufe umbiegen können. */
	@MockitoSpyBean
	private OrderRepository orders;

	@Autowired
	private AppUserRepository users;

	@Autowired
	private OrderService service;

	@Test
	void crashAfterRefund_rollsBackEverything() {
		AppUser anna = users.findByEmail(ANNA).orElseThrow();
		Order order = orders.save(new Order("SAP", 2, new BigDecimal("231.40"), anna.getId()));
		BigDecimal before = anna.getBalance();
		// Absturz simulieren: Speichern der stornierten Order schlägt fehl.
		doThrow(new IllegalStateException("Datenbank weg"))
			.when(orders).save(argThat(o -> o.getStatus() == OrderStatus.CANCELLED));

		assertThatThrownBy(() -> service.cancel(order.getId(), ANNA)).isInstanceOf(IllegalStateException.class);

		assertThat(users.findByEmail(ANNA).orElseThrow().getBalance())
			.as("Guthaben nach dem Absturz").isEqualByComparingTo(before);
		assertThat(orders.findById(order.getId()).orElseThrow().getStatus())
			.as("Status nach dem Absturz").isEqualTo(OrderStatus.OPEN);
	}
}
