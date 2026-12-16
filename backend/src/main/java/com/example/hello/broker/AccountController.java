package com.example.hello.broker;

import java.math.BigDecimal;
import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.hello.security.AppUserRepository;

/** Wer bin ich, wie viel Guthaben habe ich? Das Frontend prüft hiermit auch den Login. */
@RestController
public class AccountController {

	public record AccountDto(String email, BigDecimal balance) {
	}

	private final AppUserRepository users;

	public AccountController(AppUserRepository users) {
		this.users = users;
	}

	@GetMapping("/api/account")
	public AccountDto me(Principal me) {
		var user = users.findByEmail(me.getName()).orElseThrow();
		return new AccountDto(user.getEmail(), user.getBalance());
	}
}
