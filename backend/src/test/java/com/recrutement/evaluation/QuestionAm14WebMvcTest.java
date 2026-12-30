package com.recrutement.evaluation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.status;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.evaluation.dto.QuestionRequest;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = QuestionController.class)
@Import({
        SecurityConfig.class,
        JwtConfig.class,
        JwtAuthenticationConfig.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class QuestionAm14WebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuestionService questionService;

    private static final String QUESTION_JSON = """
            {
                "type": "QCM",
                "enonce": "Quel outil permet de gérer les versions du code ?",
                "points": 2,
                "choix": [
                    {"libelle": "Git", "correct": true},
                    {"libelle": "Excel", "correct": false}
                ]
            }
            """;

    private static RequestPostProcessor jeton(String role) {

        return jwt()
                .jwt(j -> j.subject(UUID.randomUUID().toString())
                        .claim("email", role.toLowerCase() + "@test.fr")
                        .claim("role", role))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void unVisiteurNePeutPasCreerUneQuestion() throws Exception {

        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(QUESTION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(questionService);
    }

    @Test
    void unCandidatNePeutPasCreerUneQuestion() throws Exception {

        mockMvc.perform(post("/api/questions")
                        .with(jeton("CANDIDAT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(QUESTION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(questionService);
    }

    @Test
    void laRhPeutCreerUneQuestion() throws Exception {

        mockMvc.perform(post("/api/questions")
                        .with(jeton("RH"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(QUESTION_JSON))
                .andExpect(status().isCreated());

        verify(questionService).creer(any(QuestionRequest.class));
    }
}