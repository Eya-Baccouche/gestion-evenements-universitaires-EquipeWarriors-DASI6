package com.warriors.feedback;

import com.warriors.feedback.config.SecurityConfig;
import com.warriors.feedback.feedback.controller.FeedbackController;
import com.warriors.feedback.feedback.model.Avis;
import com.warriors.feedback.feedback.service.AvisService;
import com.warriors.feedback.intervenants.controller.IntervenantController;
import com.warriors.feedback.intervenants.model.Affectation;
import com.warriors.feedback.intervenants.model.Intervenant;
import com.warriors.feedback.intervenants.service.IntervenantService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({FeedbackController.class, IntervenantController.class})
@Import(SecurityConfig.class)
@ActiveProfiles("prod")
class FeedbackSecurityTest {

    @Autowired MockMvc mvc;
    @MockBean AvisService avisService;
    @MockBean IntervenantService intervenantService;
    @MockBean JwtDecoder jwtDecoder;

    private String token(String nom, Object userId, String... roles) {
        Jwt.Builder b = Jwt.withTokenValue(nom).header("alg", "none").subject("uuid-keycloak")
                .claim("realm_access", Map.of("roles", List.of(roles)))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600));
        if (userId != null) b.claim("user_id", userId);
        when(jwtDecoder.decode(nom)).thenReturn(b.build());
        return "Bearer " + nom;
    }

    private static final String AVIS = "{\"participantId\":1,\"note\":5,\"commentaire\":\"ok\"}";

    @Test
    void sansJeton_401() throws Exception {
        mvc.perform(get("/speakers")).andExpect(status().isUnauthorized());
        mvc.perform(post("/events/3/feedback").contentType(MediaType.APPLICATION_JSON).content(AVIS))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void participant_deposeAvis_leParticipantVientDuJeton() throws Exception {
        when(avisService.deposerAvis(eq(3L), any(Avis.class))).thenReturn(new Avis());
        mvc.perform(post("/events/3/feedback").header("Authorization", token("p42", 42L, "PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON).content(AVIS))
                .andExpect(status().isCreated());
        ArgumentCaptor<Avis> captor = ArgumentCaptor.forClass(Avis.class);
        verify(avisService).deposerAvis(eq(3L), captor.capture());
        assertEquals(42L, captor.getValue().getParticipantId());
    }

    @Test
    void jetonSansUserId_deriveIdDeterministeDepuisSub() throws Exception {
        when(avisService.deposerAvis(eq(3L), any(Avis.class))).thenReturn(new Avis());
        mvc.perform(post("/events/3/feedback").header("Authorization", token("sans-id", null, "PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON).content(AVIS))
                .andExpect(status().isCreated());
        ArgumentCaptor<Avis> captor = ArgumentCaptor.forClass(Avis.class);
        verify(avisService).deposerAvis(eq(3L), captor.capture());
        long attendu = ("uuid-keycloak".hashCode() & 0x7fffffffL);
        assertEquals(attendu == 0L ? 1L : attendu, captor.getValue().getParticipantId());
    }

    @Test
    void supprimerUnAvis_reserveAdmin() throws Exception {
        mvc.perform(delete("/events/3/feedback/1").header("Authorization", token("p1", 1L, "PARTICIPANT")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/events/3/feedback/1").header("Authorization", token("a1", 2L, "ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void affecter_reserveAdminEtOrganisateur() throws Exception {
        String body = "{\"intervenantId\":1,\"evenementId\":2,\"role\":\"JURY\"}";
        when(intervenantService.affecter(any(Affectation.class))).thenReturn(new Affectation());
        mvc.perform(post("/assignments").header("Authorization", token("p2", 3L, "PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/assignments").header("Authorization", token("o1", 4L, "ORGANISATEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void lecture_toutUtilisateurConnecte() throws Exception {
        when(intervenantService.getAllIntervenants()).thenReturn(List.<Intervenant>of());
        mvc.perform(get("/speakers").header("Authorization", token("p3", 5L, "PARTICIPANT")))
                .andExpect(status().isOk());
    }
}
