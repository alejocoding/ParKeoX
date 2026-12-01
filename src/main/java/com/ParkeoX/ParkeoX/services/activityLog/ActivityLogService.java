package com.ParkeoX.ParkeoX.services.activityLog;

import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityCountDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogFilterDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogResponseDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogSummaryDTO;
import com.ParkeoX.ParkeoX.constants.ActivityConstants;
import com.ParkeoX.ParkeoX.mappers.Mapper;
import com.ParkeoX.ParkeoX.models.ActivityLog;
import com.ParkeoX.ParkeoX.models.Users;
import com.ParkeoX.ParkeoX.repository.activityLogRepository.ActivityLogRepository;
import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor

public class ActivityLogService implements IActivityLogService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int TOP_USERS = 5;
    private static final String ANONYMOUS_LABEL = "(anonimo)";

    private final ActivityLogRepository repo;
    private final UsersRepository usersRepository;
    private final ActivityLogWriter writer;
    private final EntityManager entityManager;

    @Override
    public void record(ActivityLog entry) {
        writer.save(entry);
    }

    @Override
    public void recordAuthEvent(String email, String action, int statusCode, String details) {
        ActivityLog.ActivityLogBuilder entry = ActivityLog.builder()
                .userEmail(email)
                .action(action)
                .resource(ActivityConstants.RESOURCE_AUTH)
                .statusCode(statusCode)
                .success(statusCode < 400)
                .details(details);

        // La peticion solo es accesible desde el hilo actual: se lee aqui, antes de pasar al hilo asincrono.
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            entry.method(request.getMethod())
                    .path(request.getRequestURI())
                    .ipAddress(forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr())
                    .userAgent(request.getHeader("User-Agent"));
        } else {
            entry.method("N/A").path("N/A");
        }

        record(entry.build());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ActivityLogResponseDTO> findAll(ActivityLogFilterDTO filter, int page, int size, String callerEmail, boolean superAdmin) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        return repo.findAll(buildSpec(filter, callerEmail, superAdmin), pageable).map(Mapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public ActivityLogSummaryDTO summary(ActivityLogFilterDTO filter, String callerEmail, boolean superAdmin) {
        Specification<ActivityLog> spec = buildSpec(filter, callerEmail, superAdmin);

        Specification<ActivityLog> failed = spec.and((root, query, cb) -> cb.isFalse(root.get("success")));
        Specification<ActivityLog> logins = spec.and(hasAction(ActivityConstants.LOGIN_SUCCESS));
        Specification<ActivityLog> failedLogins = spec.and(hasAction(ActivityConstants.LOGIN_FAILED));
        Specification<ActivityLog> withUser = spec.and((root, query, cb) -> cb.isNotNull(root.get("userEmail")));

        return ActivityLogSummaryDTO.builder()
                .total(repo.count(spec))
                .failed(repo.count(failed))
                .logins(repo.count(logins))
                .failedLogins(repo.count(failedLogins))
                .byAction(countBy(spec, "action", Integer.MAX_VALUE))
                .topUsers(countBy(withUser, "userEmail", TOP_USERS))
                .build();
    }

    private Specification<ActivityLog> hasAction(String action) {
        return (root, query, cb) -> cb.equal(root.get("action"), action);
    }

    // COUNT(*) agrupado por una columna, de mayor a menor.
    private List<ActivityCountDTO> countBy(Specification<ActivityLog> spec, String field, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Object[]> query = cb.createQuery(Object[].class);
        Root<ActivityLog> root = query.from(ActivityLog.class);
        Expression<Long> count = cb.count(root);

        query.multiselect(root.get(field), count)
                .where(spec.toPredicate(root, query, cb))
                .groupBy(root.get(field))
                .orderBy(cb.desc(count));

        return entityManager.createQuery(query)
                .setMaxResults(limit)
                .getResultList().stream()
                .map(row -> new ActivityCountDTO(row[0] == null ? ANONYMOUS_LABEL : row[0].toString(), (Long) row[1]))
                .toList();
    }

    private Specification<ActivityLog> buildSpec(ActivityLogFilterDTO filter, String callerEmail, boolean superAdmin) {
        // Un ADMIN solo ve la actividad de su propia compania; solo el SUPERADMIN puede filtrar por otra.
        String scopedNit = filter.getCompanyNit();
        boolean denyAll = false;
        if (!superAdmin) {
            scopedNit = usersRepository.findWithRoleAndCompanyByEmail(callerEmail)
                    .map(Users::getCompany)
                    .map(company -> company.getNit())
                    .orElse(null);
            denyAll = scopedNit == null;
        }

        String nit = scopedNit;
        boolean deny = denyAll;

        return (root, query, cb) -> {
            if (deny) {
                return cb.disjunction();
            }

            List<Predicate> predicates = new ArrayList<>();
            if (nit != null && !nit.isBlank()) {
                predicates.add(cb.equal(root.get("companyNit"), nit));
            }
            if (filter.getEmail() != null && !filter.getEmail().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("userEmail")), "%" + filter.getEmail().trim().toLowerCase() + "%"));
            }
            if (filter.getAction() != null && !filter.getAction().isBlank()) {
                predicates.add(cb.equal(root.get("action"), filter.getAction().trim().toUpperCase()));
            }
            if (filter.getResource() != null && !filter.getResource().isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("resource")), filter.getResource().trim().toLowerCase()));
            }
            if (filter.getSuccess() != null) {
                predicates.add(cb.equal(root.get("success"), filter.getSuccess()));
            }
            if (filter.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.getFrom()));
            }
            if (filter.getTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.getTo()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
