package org.example.vinany.config;

import jakarta.servlet.DispatcherType;
import org.example.vinany.repositories.UtilisateurRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

/**
 * Tout est refusé par défaut. L'interface passe par le proxy Vite, donc par une seule origine :
 * aucune règle CORS n'est ouverte.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securite(HttpSecurity http, UtilisateurRepository utilisateurs,
                                        ReponseSecurite reponses, AccesPageActive pageActive,
                                        SecurityContextRepository contextes, CsrfTokenRepository jetonsCsrf) throws Exception {
        return http
                .authorizeHttpRequests(regles -> regles
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/inscription", "/auth/connexion").permitAll()
                        // Retour de Meta : sans session ou sans demande en cours, il renvoie seulement vers l'interface.
                        .requestMatchers(HttpMethod.GET, "/facebook/retour").permitAll()
                        .requestMatchers("/auth/**").authenticated()
                        .requestMatchers("/", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                                "/v3/api-docs.yaml", "/api/config/columns/**",
                                "/pages", "/collecte/rapide", "/facebook/**").hasAuthority(Droits.COMPTE_PRET)
                        .requestMatchers("/pages/{id}/**").access(pageActive.pageDuChemin())
                        .anyRequest().access(pageActive.pageDuCompte()))
                .csrf(csrf -> csrf.csrfTokenRepository(jetonsCsrf))
                .securityContext(contexte -> contexte.securityContextRepository(contextes))
                .addFilterAfter(new SessionCompteFilter(utilisateurs), SecurityContextHolderFilter.class)
                .exceptionHandling(refus -> refus
                        .authenticationEntryPoint(reponses)
                        .accessDeniedHandler(reponses))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    public SecurityContextRepository contextesDeSession() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CsrfTokenRepository jetonsCsrf() {
        return new HttpSessionCsrfTokenRepository();
    }

    /** Évite l'utilisateur par défaut de Spring Boot. La connexion passe par CompteService. */
    @Bean
    public UserDetailsService aucunUtilisateurParDefaut() {
        return identifiant -> {
            throw new UsernameNotFoundException("Connexion par /auth/connexion uniquement");
        };
    }
}
