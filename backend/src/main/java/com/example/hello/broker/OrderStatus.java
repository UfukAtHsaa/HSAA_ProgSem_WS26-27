package com.example.hello.broker;

/** Lebenszyklus einer Order: offen -> ausgeführt oder offen -> storniert. Mehr Übergänge gibt es nicht. */
public enum OrderStatus {
	OPEN, EXECUTED, CANCELLED
}
