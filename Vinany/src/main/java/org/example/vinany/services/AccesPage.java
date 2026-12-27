package org.example.vinany.services;

/**
 * Page et jeton utilisés pendant toute une opération. Transmis à chaque appel vers Meta :
 * une tâche commencée sur une page ne peut pas en changer en cours de route.
 */
public record AccesPage(String fbPageId, String jeton) {

    /** Le jeton ne doit pas apparaître dans un journal. */
    @Override
    public String toString() {
        return "AccesPage[" + fbPageId + "]";
    }
}
