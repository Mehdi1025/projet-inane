package com.recrutement.statistique;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

import com.recrutement.common.exception.GlobalExceptionHandler;
import com.recrutement.config.JwtAuthenticationConfig;
import com.recrutement.config.JwtConfig;
import com.recrutement.config.SecurityConfig;
import com.recrutement.statistique.dto.TableauDeBordResponse;
import com.recrutement.statistique.dto.TableauDeBordResponse.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(controllers = ExportStatistiquesController.class)
@Import({
        SecurityConfig.class,
        JwtConfig.class,
        JwtAuthenticationConfig.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class ExportStatistiquesControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatistiqueService statistiqueService;

    private static RequestPostProcessor jeton(String role) {
        return jwt()
                .jwt(j -> j.subject(UUID.randomUUID().toString())
                        .claim("email", role.toLowerCase() + "@test.fr")
                        .claim("role", role))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_" + role));
    }

    private TableauDeBordResponse statistiques() {

        return new TableauDeBordResponse(
                new StatsOffres(0, Map.of()),
                new StatsCandidatures(0, Map.of(), 0, 0),
                new StatsOnboarding(0, 0, 0),
                List.of());
    }

    @Test
    void sansConnexionExportRefuse() throws Exception {

        mockMvc.perform(get("/api/statistiques/export"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unCandidatNePeutPasExporter() throws Exception {

        mockMvc.perform(get("/api/statistiques/export")
                        .with(jeton("CANDIDAT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void laRhPeutExporter() throws Exception {

        TableauDeBordResponse stats = statistiques();
        when(statistiqueService.tableauDeBord())
                .thenReturn(stats);

        mockMvc.perform(get("/api/statistiques/export")
                        .with(jeton("RH")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"statistiques-passerelle.csv\""))
                .andExpect(content().bytes(
                        ExportStatistiquesCsv.generer(stats)));
    }

    @Test
    void unRecruteurPeutExporter() throws Exception {

        when(statistiqueService.tableauDeBord())
                .thenReturn(statistiques());

        mockMvc.perform(get("/api/statistiques/export")
                        .with(jeton("RECRUTEUR")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }
}