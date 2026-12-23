package com.lankaledger.core_banking;


import com.lankaledger.core_banking.model.Account;
import com.lankaledger.core_banking.repository.AccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class AccountOptimisticLockTest {
    @Autowired
    AccountRepository accounts;

    @Test
    void concurrentIncrementsDoNotLoseUpdates() throws Exception{
        UUID userId = UUID.randomUUID();
        String accountNumber = UUID.randomUUID().toString().replace("-","").substring(0,20);
        UUID accountId = accounts.insert(userId,accountNumber, BigDecimal.ZERO);

        int threads = 10;
        int incrementsPerThread = 1;
        BigDecimal increment = new BigDecimal("100.00");

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads * incrementsPerThread);

        for(int t = 0; t< threads; t++){
            pool.submit(()-> {
                try{
                    start.await();
                    for (int i=0; i< incrementsPerThread; i++){
                        applyWithRetry(accountId, increment);
                    }
                }catch (InterruptedException | IllegalAccessException e){
                    Thread.currentThread().interrupt();
                }finally {
                    done.countDown();
                }
            });

        }
        start.countDown();
        boolean finished = done.await(30, TimeUnit.SECONDS);
        pool.shutdown();;
        assertThat(finished).as("all threads should finish within 30s").isTrue();

        Account finalAccount = accounts.findById(accountId).orElseThrow();
        assertThat(finalAccount.balance()).as("10 concurrent increment of 100.00 must total 1000.00 - no lost updates").isEqualByComparingTo("1000.00");
        assertThat(finalAccount.version()).isEqualTo(10L);
    }

    private void applyWithRetry(UUID accountId, BigDecimal increment) throws IllegalAccessException {
        for(int attempt = 0; attempt <50; attempt++){
            Account current= accounts.findById(accountId).orElseThrow();
            BigDecimal next = current.balance().add(increment);
            int updated = accounts.updateBalanceWithVersion(accountId,next, current.version());

            if(updated == 1){
                return;
            }
        }
        throw new IllegalStateException("Could not apply update after 50 retries");
    }
}
