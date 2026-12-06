package com.clientapp.repository;

import com.clientapp.entity.Role;
import com.clientapp.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Tenant-scoped methods take firmId explicitly (in addition to Hibernate's automatic @TenantId filter).
 * findByEmail is global on purpose: it is used for login, where no tenant is known yet.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByIdAndFirmId(Long id, Long firmId);

    List<User> findAllByFirmIdOrderByFullNameAsc(Long firmId);

    long countByFirmIdAndRoleAndEnabledTrue(Long firmId, Role role);
}
