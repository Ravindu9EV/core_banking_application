package com.lankaledger.core_banking.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LedgerEntry (
    UUID id,UUID transactionId,UUID accountId,String entryType,BigDecimal amount,BigDecimal runningBalance, OffsetDateTime createdAt
){}
