package com.example.hello.broker;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.hello.security.AppUser;
import com.example.hello.security.AppUserRepository;

/** Hier stehen die fachlichen Regeln. Controller und Repository bleiben dumm. */
@Service
public class OrderService {

	private final OrderRepository orders;
	private final InstrumentRepository instruments;
	private final AppUserRepository users;

	// Kein new: Spring reicht die Repositories über den Konstruktor hinein.
	public OrderService(OrderRepository orders, InstrumentRepository instruments, AppUserRepository users) {
		this.orders = orders;
		this.instruments = instruments;
		this.users = users;
	}

	/** Eine Order des angemeldeten Kunden. Fremde Orders gibt es für ihn nicht: 404. */
	public OrderDto find(long id, String email) {
		return OrderDto.from(ownOrder(id, currentUser(email)));
	}

	public List<OrderDto> mine(String email) {
		return orders.findByOwnerIdOrderByIdDesc(currentUser(email).getId()).stream().map(OrderDto::from).toList();
	}

	@Transactional
	public OrderDto place(CreateOrderRequest req, String email) {
		Instrument instrument = instruments.findBySymbol(req.symbol())
			.orElseThrow(() -> new IllegalArgumentException("Wertpapier " + req.symbol() + " gibt es nicht."));
		AppUser me = currentUser(email);
		// Der Preis kommt aus der Datenbank, nie aus dem Request.
		Order order = new Order(instrument.getSymbol(), req.quantity(), instrument.getPrice(), me.getId());
		if (me.getBalance().compareTo(order.total()) < 0) {
			throw new ConflictException("Dein Guthaben reicht nicht: " + order.total() + " € nötig, " + me.getBalance() + " € da.");
		}
		me.debit(order.total());
		return OrderDto.from(orders.save(order));
	}

	/**
	 * Storno durch den Kunden. Alles in EINER Transaktion: Entweder ist die Order
	 * storniert UND das Geld zurück, oder nichts von beidem.
	 */
	@Transactional // DEMO 6: auskommentieren -> OrderCancelTransactionTests wird rot
	public OrderDto cancel(long id, String email) {
		AppUser me = currentUser(email);
		Order order = ownOrder(id, me);   // 1. nur eigene Orders, sonst 404
		order.cancel();                   // 2. nur offene Orders, sonst 409
		me.credit(order.total());         // 3. Geld zurück aufs Konto
		users.save(me);
		orders.save(order);
		// In einer Transaktion wären beide save() nicht nötig: JPA merkt sich geänderte
		// Entities und schreibt sie beim Commit (UPDATE). Sie stehen hier, damit man in
		// DEMO 6 sieht, was ohne Transaktion passiert: Jedes save() schreibt sofort.
		return OrderDto.from(order);
	}

	/** Für Admins: Die Börse meldet "ausgeführt". Danach ist kein Storno mehr möglich. */
	@Transactional
	public OrderDto execute(long id) {
		Order order = orders.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " gibt es nicht."));
		order.execute();
		return OrderDto.from(order);
	}

	/** Für Admins: alle Orders, optional nach Symbol gefiltert. */
	public PageResponse<OrderDto> all(String symbol, Pageable pageable) {
		var page = (symbol == null) ? orders.findAll(pageable) : orders.findBySymbol(symbol, pageable);
		return PageResponse.from(page.map(OrderDto::from));
	}

	/**
	 * Die Eigentümer-Prüfung für alle Kunden-Endpunkte an einer Stelle.
	 * Eine fremde Order behandeln wir wie eine, die es nicht gibt: 404 verrät nicht, dass sie existiert.
	 */
	private Order ownOrder(long id, AppUser me) {
		return orders.findById(id)
			.filter(o -> o.getOwnerId().equals(me.getId())) // DEMO 5: diese Zeile auskommentieren
			.orElseThrow(() -> new NotFoundException("Order " + id + " gibt es nicht."));
	}

	private AppUser currentUser(String email) {
		return users.findByEmail(email).orElseThrow();
	}
}
