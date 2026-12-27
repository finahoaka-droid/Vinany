package org.example.vinany.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.PreferenceColonnes;
import org.example.vinany.models.PreferenceColonnesId;
import org.example.vinany.repositories.PreferenceColonnesRepository;
import org.example.vinany.services.interfaces.ColumnVisibilityService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Colonnes visibles par compte. Le fichier column-visibility.json fournit les valeurs par défaut,
 * il est seulement lu. Les choix sont enregistrés dans preference_colonnes.
 */
@Slf4j
@Service
public class DefaultColumnVisibilityService implements ColumnVisibilityService {

    /** Contenu binaire d'un modèle, jamais affichable. */
    private static final String COLONNE_INTERDITE = "modeleBinaire";
    private static final Set<String> VUES = Set.of("list", "detail");
    private static final Map<String, Set<String>> COLONNES = Map.of(
            "donneesfacebookbrute", colonnes(DonneesFacebookBrute.class),
            "donneesfacebookencoded", colonnes(DonneesFacebookEncoded.class),
            "modelesclassificationfacebook", colonnes(ModelesClassificationFacebook.class));

    private final String configFilePath;
    private final PreferenceColonnesRepository preferences;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private volatile Map<String, Map<String, List<String>>> valeursParDefaut = Map.of();
    private long lastModifiedTime = 0L;

    public DefaultColumnVisibilityService(@Value("${app.config.column-visibility.file}") String configFilePath,
                                          PreferenceColonnesRepository preferences) {
        this.configFilePath = configFilePath;
        this.preferences = preferences;
    }

    @PostConstruct
    public void loadConfig() {
        reloadIfChanged();
    }

    @Scheduled(fixedDelay = 2000) 
    public void checkForChanges() {
        reloadIfChanged();
    }

    private synchronized void reloadIfChanged() {
        File file = new File(configFilePath);
        long currentLastModified = file.lastModified();
        if (currentLastModified <= this.lastModifiedTime) {
            return;
        }
        this.lastModifiedTime = currentLastModified;
        try {
            valeursParDefaut = objectMapper.readValue(file, new TypeReference<>() {});
            log.info("Colonnes par défaut chargées");
        } catch (IOException e) {
            log.error("Colonnes par défaut illisibles, les précédentes sont conservées : {}", e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getVisibleFields(UUID utilisateurId, String entityName, String componentType) {
        PreferenceColonnesId id = cle(utilisateurId, entityName, componentType);
        return preferences.findById(id)
                .map(PreferenceColonnes::getColonnes)
                .orElseGet(() -> parDefaut(id));
    }

    @Override
    @Transactional
    public void updateVisibleFields(UUID utilisateurId, String entityName, String componentType, List<String> fields) {
        PreferenceColonnesId id = cle(utilisateurId, entityName, componentType);
        List<String> choisies = fields.stream().distinct().toList();
        if (!COLONNES.get(id.getEntiteCode()).containsAll(choisies)) {
            throw new IllegalArgumentException("La liste contient une colonne inconnue");
        }
        PreferenceColonnes preference = preferences.findById(id).orElseGet(PreferenceColonnes::new);
        preference.setId(id);
        preference.setColonnes(choisies);
        preference.setDateModification(OffsetDateTime.now());
        preferences.save(preference);
    }

    @Override
    @Transactional
    public List<String> resetVisibleFields(UUID utilisateurId, String entityName, String componentType) {
        PreferenceColonnesId id = cle(utilisateurId, entityName, componentType);
        preferences.deleteById(id);
        return parDefaut(id);
    }

    private List<String> parDefaut(PreferenceColonnesId id) {
        return valeursParDefaut.getOrDefault(id.getEntiteCode(), Map.of())
                .getOrDefault(id.getVueCode(), List.of()).stream()
                .filter(c -> !COLONNE_INTERDITE.equals(c))
                .toList();
    }

    private static PreferenceColonnesId cle(UUID utilisateurId, String entityName, String componentType) {
        String entite = entityName.toLowerCase(Locale.ROOT);
        String vue = componentType.toLowerCase(Locale.ROOT);
        if (!COLONNES.containsKey(entite) || !VUES.contains(vue)) {
            throw new ResourceNotFoundException("Aucun réglage de colonnes pour cette liste");
        }
        return new PreferenceColonnesId(utilisateurId, entite, vue);
    }

    private static Set<String> colonnes(Class<?> entite) {
        return Arrays.stream(entite.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .map(Field::getName)
                .filter(nom -> !COLONNE_INTERDITE.equals(nom))
                .collect(Collectors.toUnmodifiableSet());
    }
}
