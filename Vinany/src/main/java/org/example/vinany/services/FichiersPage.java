package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Un dossier par page rattachée, pour les traces de collecte et le jeu d'entraînement. */
@Slf4j
@Component
public class FichiersPage {

    private final Path racine;

    public FichiersPage(@Value("${app.collecte.csv-output-dir}") String racine) {
        this.racine = Path.of(racine).toAbsolutePath();
    }

    public Path dossier(UUID page) throws IOException {
        return Files.createDirectories(racine.resolve(page.toString()));
    }

    /** À appeler après la validation en base. Un échec laisse des fichiers à retirer à la main. */
    public void supprimer(UUID page) {
        try {
            FileSystemUtils.deleteRecursively(racine.resolve(page.toString()));
        } catch (IOException e) {
            log.error("Fichiers à supprimer à la main : {}", racine.resolve(page.toString()));
        }
    }
}
