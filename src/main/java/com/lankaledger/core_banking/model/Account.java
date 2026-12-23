package com.lankaledger.core_banking.model;

import lombok.SneakyThrows;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Account (
        UUID id, UUID userId, String accountNumber, String currency, BigDecimal balance, String status, long version, OffsetDateTime createdAt, OffsetDateTime updatedAt
        ){

    @SneakyThrows
    public Account{
        if(balance == null || balance.signum()<0){
            throw new IllegalAccessException("balance must be non-negative");
        }
    }
    public boolean isActive(){
        return"Active".equals(status);
    }
}
