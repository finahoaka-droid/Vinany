package org.example.vinany.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class MotDePasseConfig {

    /** Argon2id avec les paramètres minimaux de l'OWASP : 19 Mio, 2 passes, 1 fil, sel de 16 octets. */
    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new Argon2PasswordEncoder(16, 32, 1, 19_456, 2);
    }
}
