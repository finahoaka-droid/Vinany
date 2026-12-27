package org.example.vinany;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info; 
import io.swagger.v3.oas.models.media.UUIDSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.example.vinany.config.CommandesLocales;
import org.example.vinany.controllers.AuthController;
import org.example.vinany.controllers.ColumnVisibilityController;
import org.example.vinany.controllers.PagesController;
import org.example.vinany.dto.PageActive;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Set;




@EnableScheduling
@SpringBootApplication
public class VinanyApplication {
    public static void main(String[] args) {
        CommandesLocales.executer(VinanyApplication.class, args).ifPresent(System::exit);
        SpringApplication.run(VinanyApplication.class, args);
    }

    /** Documente l'en-tête de choix de page sur toutes les routes qui le lisent. */
    @Bean
    public OperationCustomizer enTeteDePage() {
        Set<Class<?>> sansPage = Set.of(AuthController.class, PagesController.class, ColumnVisibilityController.class);
        return (operation, methode) -> {
            if (!sansPage.contains(methode.getBeanType())) {
                operation.addParametersItem(new HeaderParameter().name(PageActive.EN_TETE).required(false)
                        .schema(new UUIDSchema())
                        .description("Page à utiliser. Facultatif si le compte n'en possède qu'une."));
            }
            return operation;
        };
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
