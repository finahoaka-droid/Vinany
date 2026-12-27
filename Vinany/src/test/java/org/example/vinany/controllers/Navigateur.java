package org.example.vinany.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.vinany.dto.PageActive;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Navigateur simulé : garde sa session et demande un jeton CSRF avant chaque écriture. */
class Navigateur {

    static final String MDP = "phrase-de-passe-1";

    private final MockMvc mvc;
    private final ObjectMapper json;
    MockHttpSession session = new MockHttpSession();
    /** Valeur de X-Vinany-Rattachement, ou null pour ne pas envoyer l'en-tête. */
    String page;

    Navigateur(MockMvc mvc, ObjectMapper json) {
        this.mvc = mvc;
        this.json = json;
    }

    ResultActions lire(String url) throws Exception {
        return envoyer(request(HttpMethod.GET, url));
    }

    ResultActions ecrire(HttpMethod methode, String url, Object corps) throws Exception {
        JsonNode csrf = json.readTree(lire("/auth/csrf").andReturn().getResponse().getContentAsString());
        MockHttpServletRequestBuilder r = request(methode, url)
                .header(csrf.get("enTete").asText(), csrf.get("jeton").asText());
        if (corps != null) r.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corps));
        return envoyer(r);
    }

    ResultActions inscrire(String identifiant) throws Exception {
        return ecrire(HttpMethod.POST, "/auth/inscription", Map.of("identifiant", identifiant, "motDePasse", MDP));
    }

    ResultActions connecter(String identifiant, String motDePasse) throws Exception {
        return ecrire(HttpMethod.POST, "/auth/connexion", Map.of("identifiant", identifiant, "motDePasse", motDePasse));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder r) throws Exception {
        if (page != null) r.header(PageActive.EN_TETE, page);
        ResultActions reponse = mvc.perform(r.session(session));
        MockHttpSession suivante = (MockHttpSession) reponse.andReturn().getRequest().getSession(false);
        session = suivante == null || suivante.isInvalid() ? new MockHttpSession() : suivante;
        return reponse;
    }
}
