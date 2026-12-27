package org.example.vinany.services;

import java.time.OffsetDateTime;
import java.util.Set;

/**
 * Réponse de /debug_token sur le jeton d'une page.
 *
 * @param application identifiant de l'application émettrice
 * @param expiration  absente si Meta n'annonce pas d'échéance
 * @param finDonnees  date à laquelle Meta arrête l'accès aux données, même si le jeton n'expire pas
 * @param droits      permissions accordées pour cette page
 */
public record DiagnosticJeton(boolean valide, String application, OffsetDateTime emission, OffsetDateTime expiration,
                              OffsetDateTime finDonnees, Set<String> droits) {

    /** Meta ne permet pas ce diagnostic : droits et échéances inconnus. */
    public static final DiagnosticJeton ABSENT = new DiagnosticJeton(false, null, null, null, null, Set.of());

    public boolean estAbsent() {
        return application == null;
    }
}
