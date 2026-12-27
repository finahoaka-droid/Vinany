package org.example.vinany.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.example.vinany.exception.CompteException;
import org.example.vinany.models.Execution;
import org.example.vinany.repositories.ExecutionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Suivi en base des collectes et des entraînements. Un index unique interdit deux tâches actives sur une page.
 * Chaque tâche donne un signe de vie régulier : sans lui, elle est abandonnée et ne peut plus rien enregistrer.
 */
@Service
public class ExecutionService {

    static final Duration DELAI_ABANDON = Duration.ofMinutes(2);
    private static final List<String> ACTIFS = List.of(Execution.EN_ATTENTE, Execution.EN_COURS);

    private final ExecutionRepository executions;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;
    /** Tâches portées par ce serveur. */
    private final Set<UUID> suivies = ConcurrentHashMap.newKeySet();

    public ExecutionService(ExecutionRepository executions, ObjectMapper json, PlatformTransactionManager transactions) {
        this.executions = executions;
        this.json = json;
        this.transaction = new TransactionTemplate(transactions);
    }

    /** Réserve la page pour une tâche. Refuse si une autre est active. */
    public UUID ouvrir(UUID page, String type, Map<String, Object> parametres) {
        try {
            UUID id = transaction.execute(t -> {
                abandonnerMuettes(page);
                Execution e = new Execution();
                e.setRattachementId(page);
                e.setTypeCode(type);
                e.setEtatCode(Execution.EN_ATTENTE);
                e.setParametres(parametres);
                e.setDateBattement(OffsetDateTime.now());
                return executions.saveAndFlush(e).getId();
            });
            suivies.add(id);
            return id;
        } catch (DataIntegrityViolationException dejaActive) {
            throw tacheEnCours();
        }
    }

    /** Faux si la tâche a été abandonnée avant de commencer. */
    public boolean demarrer(UUID id) {
        return Boolean.TRUE.equals(transaction.execute(t -> executions.verrouiller(id)
                .filter(Execution::estActive)
                .map(e -> {
                    e.setEtatCode(Execution.EN_COURS);
                    e.setDateDebut(OffsetDateTime.now());
                    e.setDateBattement(OffsetDateTime.now());
                    return true;
                }).orElse(false)));
    }

    public void avancer(UUID id, String etape, Integer actuel, Integer total) {
        transaction.executeWithoutResult(t -> executions.avancer(id, etape, actuel, total, OffsetDateTime.now()));
    }

    /** À appeler dans la transaction qui enregistre les résultats : une tâche abandonnée n'écrit plus. */
    public Execution exigerActive(UUID id) {
        return executions.verrouiller(id).filter(Execution::estActive)
                .orElseThrow(() -> new IllegalStateException("Tâche abandonnée : " + id));
    }

    public void clore(UUID id, String etat, Object resultat) {
        transaction.executeWithoutResult(t -> executions.verrouiller(id).filter(Execution::estActive).ifPresent(e -> {
            e.setEtatCode(etat);
            e.setResultat(json.convertValue(resultat, new TypeReference<>() { }));
            e.setDateFin(OffsetDateTime.now());
        }));
        suivies.remove(id);
    }

    /** Dernière tâche de ce type sur la page. Une tâche muette est d'abord abandonnée. */
    public Optional<Execution> derniere(UUID page, String type) {
        return transaction.execute(t -> {
            Optional<Execution> e = executions.findFirstByRattachementIdAndTypeCodeOrderByDateCreationDesc(page, type);
            if (e.isEmpty() || !e.get().estActive() || !estMuette(e.get())) return e;
            abandonnerMuettes(page);
            return executions.findById(e.get().getId());
        });
    }

    /** Résultat de la dernière tâche menée à terme. */
    public <T> Optional<T> dernierResultat(UUID page, String type, Class<T> format) {
        return executions.findFirstByRattachementIdAndTypeCodeAndEtatCodeInOrderByDateCreationDesc(
                        page, type, List.of(Execution.TERMINE, Execution.PARTIEL))
                .map(e -> lire(e, format));
    }

    /** Vingt dernières tâches finies, échecs compris. */
    public List<Execution> finies(UUID page, String type) {
        return executions.findTop20ByRattachementIdAndTypeCodeAndEtatCodeInOrderByDateCreationDesc(
                page, type, List.of(Execution.TERMINE, Execution.PARTIEL, Execution.ERREUR));
    }

    public <T> T lire(Execution e, Class<T> format) {
        return e.getResultat() == null ? null : json.convertValue(e.getResultat(), format);
    }

    /** À appeler avant une suppression, page verrouillée. */
    public void exigerAucune(UUID page) {
        abandonnerMuettes(page);
        if (executions.existsByRattachementIdAndEtatCodeIn(page, ACTIFS)) throw tacheEnCours();
    }

    @Scheduled(fixedDelay = 15_000)
    void battre() {
        if (!suivies.isEmpty()) {
            transaction.executeWithoutResult(t -> executions.battre(Set.copyOf(suivies), OffsetDateTime.now()));
        }
    }

    /** Arrêt normal du serveur : les tâches en cours sont perdues, leur jeton éventuel aussi. */
    @PreDestroy
    void abandonnerTout() {
        if (!suivies.isEmpty()) {
            transaction.executeWithoutResult(t -> executions.abandonner(Set.copyOf(suivies), OffsetDateTime.now()));
        }
    }

    private void abandonnerMuettes(UUID page) {
        OffsetDateTime maintenant = OffsetDateTime.now();
        executions.abandonnerMuettes(page, maintenant.minus(DELAI_ABANDON), maintenant);
    }

    private static boolean estMuette(Execution e) {
        return e.getDateBattement() == null || e.getDateBattement().isBefore(OffsetDateTime.now().minus(DELAI_ABANDON));
    }

    private static CompteException tacheEnCours() {
        return new CompteException(HttpStatus.CONFLICT, "TACHE_EN_COURS",
                "Une collecte ou un entraînement est déjà en cours sur cette page. Attendez la fin.");
    }
}
