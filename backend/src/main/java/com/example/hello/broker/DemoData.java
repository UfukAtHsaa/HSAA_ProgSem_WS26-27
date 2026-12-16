package com.example.hello.broker;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.hello.security.AppUser;
import com.example.hello.security.AppUserRepository;

/**
 * Beispieldaten beim ersten Start: drei Wertpapiere, ein Admin, zwei Kunden mit je 10.000 € Guthaben.
 * Anna und Ben haben dasselbe Passwort (KUNDE_PASSWORD). Ben gibt es, damit man zeigen kann,
 * dass er Annas Orders weder sieht noch storniert.
 * Die Passwörter kommen aus Umgebungsvariablen (.env), nie aus dem Code.
 */
@Component
public class DemoData implements CommandLineRunner {

	private final InstrumentRepository instruments;
	private final AppUserRepository users;
	private final PasswordEncoder encoder;
	private final String adminPassword;
	private final String kundePassword;

	public DemoData(InstrumentRepository instruments, AppUserRepository users, PasswordEncoder encoder,
			@Value("${broker.admin-password}") String adminPassword,
			@Value("${broker.kunde-password}") String kundePassword) {
		this.instruments = instruments;
		this.users = users;
		this.encoder = encoder;
		this.adminPassword = adminPassword;
		this.kundePassword = kundePassword;
	}

	@Override
	public void run(String... args) {
		if (instruments.count() == 0) {
			instruments.save(new Instrument("SAP", "SAP SE", new BigDecimal("231.40")));
			instruments.save(new Instrument("SIE", "Siemens AG", new BigDecimal("198.75")));
			instruments.save(new Instrument("ALV", "Allianz SE", new BigDecimal("312.10")));
		}
		createIfMissing("admin@broker.local", adminPassword, "ADMIN", BigDecimal.ZERO);
		createIfMissing("anna@example.org", kundePassword, "KUNDE", new BigDecimal("10000.00"));
		createIfMissing("ben@example.org", kundePassword, "KUNDE", new BigDecimal("10000.00"));
	}

	private void createIfMissing(String email, String password, String role, BigDecimal balance) {
		if (users.findByEmail(email).isEmpty()) {
			AppUser user = new AppUser(email, encoder.encode(password), role);
			user.credit(balance);
			users.save(user);
		}
	}
}
