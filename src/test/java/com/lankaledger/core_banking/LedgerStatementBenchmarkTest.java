package com.lankaledger.core_banking;

import com.lankaledger.core_banking.repository.AccountRepository;
import com.lankaledger.core_banking.repository.LedgerEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
public class LedgerStatementBenchmarkTest {
    @Autowired
    AccountRepository accounts;
    @Autowired
    LedgerEntryRepository ledger;
    @Autowired
    JdbcTemplate jdbc;

    private static final int SEED_ROWS = 50_000;

    @Test
    void statementQueryUsesIndexInsteadOfSequentialScan(){
        UUID userId = UUID.randomUUID();
        UUID accountId = accounts.insert(userId,randomAccountNumber(),new BigDecimal("1000000.00"));
        UUID otherAccountId= accounts.insert(userId,randomAccountNumber(), BigDecimal.ZERO);

        UUID transactionId = UUID.randomUUID();
        jdbc.update("""
                 INSERT INTO transactions ( id,idempotency_key, source_account_id, destination_account_id, amount, status) VALUES (?,?,?,?,?,'COMPLETED')""",transactionId,"seed-"+ UUID.randomUUID(),otherAccountId,accountId,new BigDecimal("100.00"));

        jdbc.update("""
                INSERT INTO ledger_entries (transaction_id, account_id, entry_type, amount, running_balance, created_at) SELECT ?, ?, 'CREDIT', 100.00, 100.00,
                    now() - (i || ' seconds')::interval FROM generate_series(1,?) AS i 
        """, transactionId, accountId,SEED_ROWS);

        jdbc.execute("ANALYZE ledger_entries");

        OffsetDateTime from = OffsetDateTime.now().minusDays(2);
        OffsetDateTime to = OffsetDateTime.now().plusHours(1);

        List<String> withIndex = ledger.explainStatement(accountId, from,to,100);

        System.out.println("=== PLAN WITH INDEX ===");
        withIndex.forEach(System.out::println);

        jdbc.execute("SET LOCAL enable_indexscan = off");
        jdbc.execute("SET LOCAL enable_bitmapscan = off");

        List<String> withoutIndex = ledger.explainStatement(accountId, from,to,100);

        System.out.println("=== PLAN WITHOUT INDEX (simulated) ===");
        withoutIndex.forEach(System.out::println);

        String withPlan = String.join("\n",withIndex);
        String withoutPlan = String.join("\n", withoutIndex);

        assertThat(withPlan).as("with the covering index, thequery should not fail back toa Seq Scan").doesNotContain("Seq Scan");
        assertThat(withoutPlan).as("with index/bitmap scans disabled, the planner should use Seq Scan").contains("Seq Scan");

    }

    private String randomAccountNumber() {
        return UUID.randomUUID().toString().replace("-","").substring(0,20);
    }
}
