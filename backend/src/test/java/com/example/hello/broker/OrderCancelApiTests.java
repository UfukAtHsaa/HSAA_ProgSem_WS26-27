package com.example.hello.broker;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.hello.security.AppUser;
import com.example.hello.security.AppUserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integrationstest für den Storno: echter Controller, echte Security, echter Service,
 * echte Datenbank (H2). Nur der Browser fehlt.
 *
 * Jeder Test legt seine Daten selbst an. @Transactional rollt nach jedem Test zurück,
 * darum ist die Reihenfolge egal.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderCancelApiTests {

	private static final String ANNA = "anna@example.org";
	private static final String BEN = "ben@example.org";
	private static final String PASSWORD = "kunde-test";
	private static final String CANCEL = "{\"status\": \"CANCELLED\"}";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private OrderRepository orders;

	@Autowired
	private AppUserRepository users;

	private Order annasOrder;

	@BeforeEach
	void annaHasAnOpenOrder() {
		AppUser anna = users.findByEmail(ANNA).orElseThrow();
		annasOrder = orders.save(new Order("SAP", 2, new BigDecimal("231.40"), anna.getId()));
	}

	@Test
	@DisplayName("AK1: Eigene offene Order stornieren -> 200, Status storniert, Geld zurück")
	void cancel_ownOpenOrder_isCancelledAndMoneyIsBack() throws Exception {
		BigDecimal before = balanceOf(ANNA);

		mvc.perform(patch("/api/orders/" + annasOrder.getId()).with(httpBasic(ANNA, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON).content(CANCEL))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CANCELLED"));

		assertThat(statusOf(annasOrder)).isEqualTo(OrderStatus.CANCELLED);
		assertThat(balanceOf(ANNA)).isEqualByComparingTo(before.add(new BigDecimal("462.80")));
	}

	@Test
	@DisplayName("AK2: Ausgeführte Order stornieren -> 409 als Problem Details, nichts ändert sich")
	void cancel_executedOrder_is409AndNothingChanges() throws Exception {
		annasOrder.execute();
		BigDecimal before = balanceOf(ANNA);

		mvc.perform(patch("/api/orders/" + annasOrder.getId()).with(httpBasic(ANNA, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON).content(CANCEL))
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("ausgeführt")));

		assertThat(statusOf(annasOrder)).isEqualTo(OrderStatus.EXECUTED);
		assertThat(balanceOf(ANNA)).isEqualByComparingTo(before);
	}

	@Test
	@DisplayName("AK3 (R1): Ben storniert Annas Order -> 404, Annas Order bleibt offen")
	void cancel_orderOfOtherCustomer_is404AndOrderStaysOpen() throws Exception {
		BigDecimal bensBalance = balanceOf(BEN);

		mvc.perform(patch("/api/orders/" + annasOrder.getId()).with(httpBasic(BEN, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON).content(CANCEL))
			.andExpect(status().isNotFound());

		assertThat(statusOf(annasOrder)).isEqualTo(OrderStatus.OPEN);
		assertThat(balanceOf(BEN)).isEqualByComparingTo(bensBalance);
	}

	@Test
	@DisplayName("R1: Ben liest Annas Order -> 404")
	void get_orderOfOtherCustomer_is404() throws Exception {
		mvc.perform(get("/api/orders/" + annasOrder.getId()).with(httpBasic(BEN, PASSWORD)))
			.andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("R1: Bens Liste enthält Annas Order nicht")
	void list_containsOnlyOwnOrders() throws Exception {
		mvc.perform(get("/api/orders").with(httpBasic(BEN, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + annasOrder.getId() + ")]").isEmpty());
	}

	@Test
	@DisplayName("AK4: Ohne Login -> 401")
	void cancel_withoutLogin_is401() throws Exception {
		mvc.perform(patch("/api/orders/" + annasOrder.getId())
				.contentType(MediaType.APPLICATION_JSON).content(CANCEL))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("Kunde will auf EXECUTED setzen -> 400")
	void customerCannotExecute() throws Exception {
		mvc.perform(patch("/api/orders/" + annasOrder.getId()).with(httpBasic(ANNA, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"EXECUTED\"}"))
			.andExpect(status().isBadRequest());

		assertThat(statusOf(annasOrder)).isEqualTo(OrderStatus.OPEN);
	}

	private BigDecimal balanceOf(String email) {
		return users.findByEmail(email).orElseThrow().getBalance();
	}

	private OrderStatus statusOf(Order order) {
		return orders.findById(order.getId()).orElseThrow().getStatus();
	}
}
