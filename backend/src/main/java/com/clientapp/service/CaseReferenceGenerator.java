package com.clientapp.service;

import com.clientapp.entity.Times;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hands out human-readable case references: CASE-&lt;year&gt;-&lt;number&gt;, numbered per firm per year
 * (CASE-2026-0001, CASE-2026-0002, ...).
 *
 * <p>Uses one counter row per (firm, year). The UPDATE takes a row lock that is held until the
 * surrounding transaction commits, so two people creating cases at the same moment always get
 * different numbers. The UNIQUE (firm_id, reference) constraint on cases is a second safety net.
 * Plain SQL that works on both MySQL 8 and MariaDB 10.4+.
 */
@Component
public class CaseReferenceGenerator {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate separateTransaction;

    public CaseReferenceGenerator(JdbcTemplate jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.separateTransaction = new TransactionTemplate(transactionManager);
        this.separateTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String next(Long firmId) {
        int year = Times.now().atZone(ZoneOffset.UTC).getYear();
        // Make sure the counter row exists, in its own short transaction that commits at once.
        // (Doing this inside the main transaction can deadlock when two "first case of the year"
        // requests race, because InnoDB keeps the duplicate-key locks until commit.)
        separateTransaction.executeWithoutResult(status -> {
            Integer rows = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM case_reference_counters WHERE firm_id = ? AND ref_year = ?",
                    Integer.class, firmId, year);
            if (rows == null || rows == 0) {
                jdbc.update("INSERT IGNORE INTO case_reference_counters (firm_id, ref_year, last_number) VALUES (?, ?, 0)",
                        firmId, year);
            }
        });
        // This UPDATE locks the row until the case is saved and committed.
        jdbc.update("UPDATE case_reference_counters SET last_number = last_number + 1 WHERE firm_id = ? AND ref_year = ?",
                firmId, year);
        Integer number = jdbc.queryForObject(
                "SELECT last_number FROM case_reference_counters WHERE firm_id = ? AND ref_year = ?",
                Integer.class, firmId, year);
        return "CASE-%d-%04d".formatted(year, number);
    }
}
