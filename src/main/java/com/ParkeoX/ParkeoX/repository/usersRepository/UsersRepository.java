package com.ParkeoX.ParkeoX.repository.usersRepository;

import com.ParkeoX.ParkeoX.models.Users;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface UsersRepository extends JpaRepository<Users,Long> {


    Optional<Users> findByEmail(String email);

    @EntityGraph(attributePaths = {"role", "company"})
    Optional<Users> findWithRoleAndCompanyByEmail(String email);
    Optional<Users> findByCedula(String cedula);
    List<Users> findByCompanyNit(String nit);
    long countByCompany_Id(Long companyId);

    @Query("SELECT u FROM Users u WHERE u.company.nit = :nit AND u.role.rol <> :excludedRole")
    List<Users> findByCompanyNitExcludingRole(@Param("nit") String nit, @Param("excludedRole") String excludedRole);

    // ---------- Sesión única ----------

    /** Solo la columna session_id: se consulta en cada petición autenticada. */
    @Query("SELECT u.sessionId FROM Users u WHERE u.email = :email")
    Optional<String> findSessionIdByEmail(@Param("email") String email);

    /** Cierra la sesión solo si sigue siendo la vigente (no pisa un login más reciente). */
    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.sessionId = NULL WHERE u.email = :email AND u.sessionId = :sid")
    int cerrarSesion(@Param("email") String email, @Param("sid") String sid);
}
