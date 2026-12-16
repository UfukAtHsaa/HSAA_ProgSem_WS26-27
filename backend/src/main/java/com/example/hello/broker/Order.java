package com.example.hello.broker;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entity: so liegt eine Order in der Datenbank.
 * "order" ist in SQL ein reserviertes Wort, darum heißt die Tabelle "orders".
 */
@Entity
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue
	private Long id;

	private String symbol;

	private int quantity;

	private BigDecimal price;

	/** Internes Feld: geht nie an den Client (siehe OrderDto). */
	private String internalNote;

	private Long ownerId;

	/** Als Text speichern ("OPEN"), nicht als Zahl: sonst verrutscht alles, wenn jemand die Reihenfolge im Enum ändert. */
	@Enumerated(EnumType.STRING)
	private OrderStatus status = OrderStatus.OPEN;

	protected Order() {
		// für JPA
	}

	public Order(String symbol, int quantity, BigDecimal price, Long ownerId) {
		this.symbol = symbol;
		this.quantity = quantity;
		this.price = price;
		this.ownerId = ownerId;
	}

	public Long getId() {
		return id;
	}

	public String getSymbol() {
		return symbol;
	}

	public int getQuantity() {
		return quantity;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public String getInternalNote() {
		return internalNote;
	}

	public void setInternalNote(String internalNote) {
		this.internalNote = internalNote;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public OrderStatus getStatus() {
		return status;
	}

	/** Gesamtbetrag: Preis mal Menge. */
	public BigDecimal total() {
		return price.multiply(BigDecimal.valueOf(quantity));
	}

	/** Die Regel steht beim Objekt, das sie betrifft: Nur eine offene Order lässt sich stornieren. */
	public void cancel() {
		if (status != OrderStatus.OPEN) {
			throw new ConflictException("Order " + id + " ist schon " + label(status) + " und lässt sich nicht mehr stornieren.");
		}
		status = OrderStatus.CANCELLED;
	}

	/** Die Börse hat die Order ausgeführt (bei uns: ein Admin). */
	public void execute() {
		if (status != OrderStatus.OPEN) {
			throw new ConflictException("Order " + id + " ist schon " + label(status) + ".");
		}
		status = OrderStatus.EXECUTED;
	}

	private static String label(OrderStatus s) {
		return switch (s) {
			case OPEN -> "offen";
			case EXECUTED -> "ausgeführt";
			case CANCELLED -> "storniert";
		};
	}
}
