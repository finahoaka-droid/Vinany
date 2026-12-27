package org.example.vinany;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info; 
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.example.vinany.config.ReinitialisationMotDePasse;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Optional;




@EnableScheduling
@SpringBootApplication
public class VinanyApplication {
    public static void main(String[] args) {
        Optional<String> reinitialisation = ReinitialisationMotDePasse.identifiantDemande(args);
        if (reinitialisation.isPresent()) {
            System.exit(ReinitialisationMotDePasse.executer(VinanyApplication.class, reinitialisation.get()));
        }
        SpringApplication.run(VinanyApplication.class, args);
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                    .info(new Info().title("Vinany")
                    .description("Project Description")
                    .version("0.0.1-SNAPSHOT"))
                    .components(new Components().addSecuritySchemes("session", new SecurityScheme()
                            .type(SecurityScheme.Type.APIKEY)
                            .in(SecurityScheme.In.COOKIE)
                            .name("VINANY_SESSION")
                            .description("Cookie posé par /auth/connexion. Les écritures demandent aussi le jeton de /auth/csrf.")))
                    .addSecurityItem(new SecurityRequirement().addList("session"));
    }
}
