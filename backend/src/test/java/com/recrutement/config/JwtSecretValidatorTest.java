package com.recrutement.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class JwtSecretValidatorTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withUserConfiguration(JwtSecretValidator.class);

	@Test
	void refuseDemarrageSiSecretTropCourt() {
		contextRunner
				.withPropertyValues("app.jwt.secret=secret_trop_court")
				.run(context -> assertThat(context).hasFailed());
	}

	@Test
	void accepteSecretDe32CaracteresOuPlus() {
		contextRunner
				.withPropertyValues("app.jwt.secret=secret-jwt-valide-32-caracteres-mini")
				.run(context -> assertThat(context).hasNotFailed());
	}

}