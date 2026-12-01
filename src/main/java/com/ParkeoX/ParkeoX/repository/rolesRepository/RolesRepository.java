package com.ParkeoX.ParkeoX.repository.rolesRepository;

import com.ParkeoX.ParkeoX.models.Roles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RolesRepository extends JpaRepository<Roles, Long> {

    Optional<Roles> findByRol(String rol);

    /** Codigos de permiso de un rol sin cargar la entidad completa. */
    @Query("SELECT p.code FROM Roles r JOIN r.permissions p WHERE r.rol = :rol")
    List<String> findPermissionCodesByRol(@Param("rol") String rol);
}
