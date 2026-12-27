package org.example.vinany.repositories;

import org.example.vinany.models.PermissionMeta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PermissionMetaRepository extends JpaRepository<PermissionMeta, String> {

    List<PermissionMeta> findAllByOrderByOrdre();
}
