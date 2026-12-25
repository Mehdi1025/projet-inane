package com.recrutement.evaluation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A5 : la banque de questions (avec les bonnes réponses) est interdite aux candidats. */
@WebMvcTest(controllers = QuestionController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtAuthenticationConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class QuestionControllerWebMvcTest {

	@Autowired private MockMvc mockMvc;
	@MockitoBean private QuestionService questionService;

	@Test
	void sansJetonLaBanqueDeQuestionsEstRefusee() throws Exception {
		mockMvc.perform(get("/api/questions")).andExpect(status().isUnauthorized());
	}

	@Test
	void unCandidatNePeutPasVoirLaBanqueDeQuestions() throws Exception {
		mockMvc.perform(get("/api/questions").with(Jetons.role("CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void unRecruteurPeutVoirLaBanqueDeQuestions() throws Exception {
		mockMvc.perform(get("/api/questions").with(Jetons.role("RECRUTEUR"))).andExpect(status().isOk());
	}

}
