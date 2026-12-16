package com.example.hello.broker;

/** Fachliche Regel verletzt, z. B. Storno einer ausgeführten Order. Der ApiExceptionHandler macht daraus 409. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
