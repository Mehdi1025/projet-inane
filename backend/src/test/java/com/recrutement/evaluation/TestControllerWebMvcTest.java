package com.recrutement.evaluation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.support.Jetons;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A5 : la composition des tests est réservée à la RH et aux recruteurs. */
@WebMvcTest(controllers = TestController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class TestControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private TestService testService;

	private final UUID id = UUID.randomUUID();

	@Test
	void sansJetonLesTestsSontRefuses() throws Exception {
		mockMvc.perform(get("/api/tests")).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasVoirLesTestsEtLeursReponses() throws Exception {
		mockMvc.perform(get("/api/tests").with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurPeutVoirLesTests() throws Exception {
		mockMvc.perform(get("/api/tests").with(Jetons.role("RECRUTEUR"))).andExpect(status().isOk());
	}

}
