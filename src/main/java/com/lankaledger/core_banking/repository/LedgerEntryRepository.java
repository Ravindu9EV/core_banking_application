package com.lankaledger.core_banking.repository;

import com.lankaledger.core_banking.model.LedgerEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class LedgerEntryRepository {
    private final JdbcTemplate jdbc;


    private static final RowMapper<LedgerEntry> MAPPER=(rs, rowNum) -> new  LedgerEntry(
            rs.getObject("id", UUID.class),
            rs.getObject("transaction_id", UUID.class),
            rs.getObject("account_id", UUID.class),
            rs.getString("entry_type"),
            rs.getBigDecimal("amount"),
            rs.getBigDecimal("running_balance"),
            rs.getObject("created_at", OffsetDateTime.class)
    );

    public void insert(UUID transactionId, UUID accountId, String entryType, BigDecimal amount,BigDecimal runningBalance){
        jdbc.update("""
                INSERT INTO ledger_entries(transaction_id, account_id,entry_type, amount, running_balance) VALUES (?,?,?,?,?)
""", transactionId, accountId, entryType, amount, runningBalance);
    }

    public List<LedgerEntry> findStatement(UUID accountId,OffsetDateTime from, OffsetDateTime to,int limit){
        return jdbc.query("""
                SELECT id, transaction_id, account_id, entry_type, amount, running_balance, created_at FROM ledger_entries WHERE account_id = ? AND created_at BETWEEN ? AND ? ORDER BY created_at DESC LIMIT ? """,MAPPER,accountId,from,to,limit);
    }

    public List<String> explainStatement(UUID accountId, OffsetDateTime from, OffsetDateTime to, int limit){
        return jdbc.queryForList("""
            EXPLAIN (ANALYZE ,BUFFERS , FORMAT TEXT)
            SELECT id, transaction_id,account_id, entry_type,amount, running_balance, created_at FROM ledger_entries WHERE account_id = ? AND created_at BETWEEN ? AND ? ORDER BY created_at DESC LIMIT ?
""", String.class, accountId, from, to,limit);
    }
}
