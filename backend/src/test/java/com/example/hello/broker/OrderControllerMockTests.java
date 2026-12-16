package com.example.hello.broker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.hello.security.SecurityConfig;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VORSICHT, Lehrbeispiel: Dieser Test sieht aus, als prüfe er "fremde Order -> 404".
 *
 * Der Service ist aber ein Mock. Er wirft die NotFoundException nur, weil WIR es ihm
 * in der when(...)-Zeile sagen. Getestet wird nur: Der Controller macht aus der
 * Exception ein 404. Ob der echte Service die Eigentümer-Prüfung hat, weiß der Test nicht.
 *
 * DEMO 5: In OrderService.ownOrder die Prüfung auskommentieren. Dieser Test bleibt grün,
 * OrderCancelApiTests wird rot. Für R1 (nur eigene Daten) zählt der Integrationstest.
 */
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerMockTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private OrderService service;

	@Test
	void cancel_orderOfOtherCustomer_is404() throws Exception {
		when(service.cancel(1L, "ben@example.org")).thenThrow(new NotFoundException("Order 1 gibt es nicht."));

		mvc.perform(patch("/api/orders/1").with(user("ben@example.org").roles("KUNDE"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CANCELLED\"}"))
			.andExpect(status().isNotFound());
	}
}
