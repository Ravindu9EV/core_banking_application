package com.lankaledger.core_banking.repository;

import com.lankaledger.core_banking.model.Account;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AccountRepository {
    private final JdbcTemplate jdbc;

    private static final RowMapper<Account> ACCOUNT_MAPPER = (rs, rowNum)-> new Account(rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getString("account_number"),
            rs.getString("currency"),
            rs.getBigDecimal("balance"),
            rs.getString("status"),
            rs.getLong("version"),rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class));

    public UUID insert(UUID userId, String accountNumber, BigDecimal initialBalance){
        UUID id = UUID.randomUUID();
        jdbc.update("""

INSERT INTO accounts (id,user_id,account_number,balance) VALUES (?,?,?,?)""",id,userId,accountNumber,initialBalance);
        return id;
    }

    public Optional<Account> findById(UUID id){
        return jdbc.query("SELECT * FROM accounts WHERE id= ?", ACCOUNT_MAPPER,id).stream().findFirst();
    }

    //    return 1 if the row was update, 0 if another transaction already updated it
    public int updateBalanceWithVersion(UUID id, BigDecimal newBalance, long expectedVersion){
        return jdbc.update("""
            UPDATE accounts
                SET balance = ?, version = version + 1, updated_at = now() 
            WHERE id = ? AND version = ?
"""
, newBalance, id,expectedVersion);
    }
}
