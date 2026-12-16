package com.walletflow.wallet.transaction.service;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.outbox.service.OutboxService;
import com.walletflow.wallet.transaction.dto.TransactionCommand;
import com.walletflow.wallet.transaction.dto.TransactionResponse;
import com.walletflow.wallet.transaction.entity.TransactionType;
import com.walletflow.wallet.transaction.repository.TransactionRepository;
import com.walletflow.wallet.user.entity.User;
import com.walletflow.wallet.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class TransactionServiceIntegrationTest {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @MockitoBean
    private OutboxService outboxService;

    private User sender;
    private Wallet senderWallet;
    private Wallet receiverWallet;

    @BeforeEach
    void setUp() {
        sender = createUser("Sender");

        User receiver = createUser("Receiver");

        Wallet source = new Wallet(sender);
        source.credit(new BigDecimal("100000"));

        senderWallet = walletRepository.saveAndFlush(source);

        receiverWallet = walletRepository.saveAndFlush(
                new Wallet(receiver)
        );
    }

    private User createUser(String name) {
        return userRepository.saveAndFlush(
                new User(
                        name,
                        UUID.randomUUID() + "@example.com",
                        "test-password-hash"
                )
        );
    }

    private TransactionCommand transferCommand(
            String amount,
            String idempotencyKey
    ) {
        return new TransactionCommand(
                sender.getId(),
                senderWallet.getId(),
                receiverWallet.getId(),
                TransactionType.TRANSFER,
                new BigDecimal(amount),
                "Integration test transfer",
                idempotencyKey
        );
    }

    private String generateKey() {
        return UUID.randomUUID().toString();
    }

    private BigDecimal getBalance(UUID walletId) {
        return walletRepository.findById(walletId)
                .orElseThrow()
                .getBalance();
    }

    private void assertBalance(
            UUID walletId,
            String expected
    ) {
        assertEquals(
                0,
                new BigDecimal(expected)
                        .compareTo(getBalance(walletId))
        );
    }

    @Test
    void shouldTransferSuccessfully() {
        TransactionCommand command =
                transferCommand("30000", generateKey());

        TransactionResponse response =
                transactionService.process(command);

        assertNotNull(response.transactionId());

        assertEquals(
                TransactionType.TRANSFER,
                response.transactionType()
        );

        assertBalance(senderWallet.getId(), "70000");
        assertBalance(receiverWallet.getId(), "30000");

        verify(outboxService, times(1))
                .saveTransactionEvent(any());
    }

    @Test
    void shouldRejectInsufficientBalance() {
        String key = generateKey();

        TransactionCommand command =
                transferCommand("150000", key);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> transactionService.process(command)
        );

        assertEquals(
                ErrorCode.INSUFFICIENT_BALANCE,
                exception.errorCode
        );

        assertBalance(senderWallet.getId(), "100000");
        assertBalance(receiverWallet.getId(), "0");

        assertTrue(
                transactionRepository
                        .findByWalletIdAndIdempotencyKey(
                                senderWallet.getId(),
                                key
                        )
                        .isEmpty()
        );

        verifyNoInteractions(outboxService);
    }

    @Test
    void shouldReturnExistingTransactionForDuplicateRequest() {
        String key = generateKey();

        TransactionCommand command =
                transferCommand("30000", key);

        TransactionResponse first =
                transactionService.process(command);

        TransactionResponse second =
                transactionService.process(command);

        assertEquals(
                first.transactionId(),
                second.transactionId()
        );

        assertBalance(senderWallet.getId(), "70000");
        assertBalance(receiverWallet.getId(), "30000");

        verify(outboxService, times(1))
                .saveTransactionEvent(any());
    }

    @Test
    void shouldRejectSameKeyWithDifferentAmount() {
        String key = generateKey();

        transactionService.process(
                transferCommand("30000", key)
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> transactionService.process(
                        transferCommand("50000", key)
                )
        );

        assertEquals(
                ErrorCode.IDEMPOTENCY_CONFLICT,
                exception.errorCode
        );

        assertBalance(senderWallet.getId(), "70000");
        assertBalance(receiverWallet.getId(), "30000");

        verify(outboxService, times(1))
                .saveTransactionEvent(any());
    }

    @Test
    void shouldRejectMissingIdempotencyKey() {
        TransactionCommand command =
                transferCommand("30000", null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> transactionService.process(command)
        );

        assertEquals(
                ErrorCode.INVALID_IDEMPOTENCY_KEY,
                exception.errorCode
        );

        assertBalance(senderWallet.getId(), "100000");
        assertBalance(receiverWallet.getId(), "0");

        verifyNoInteractions(outboxService);
    }

    @Test
    void shouldRollbackWhenOutboxFails() {
        String key = generateKey();

        doThrow(new RuntimeException("Outbox failure"))
                .when(outboxService)
                .saveTransactionEvent(any());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> transactionService.process(
                        transferCommand("30000", key)
                )
        );

        assertEquals("Outbox failure", exception.getMessage());

        assertBalance(senderWallet.getId(), "100000");
        assertBalance(receiverWallet.getId(), "0");

        assertTrue(
                transactionRepository
                        .findByWalletIdAndIdempotencyKey(
                                senderWallet.getId(),
                                key
                        )
                        .isEmpty()
        );
    }

    @Test
    void shouldPreventDoubleSpending() throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CyclicBarrier barrier = new CyclicBarrier(2);

        Callable<String> task = () -> {
            TransactionCommand command =
                    transferCommand("80000", generateKey());

            barrier.await(10, TimeUnit.SECONDS);

            try {
                transactionService.process(command);
                return "SUCCESS";

            } catch (BusinessException exception) {
                return exception.errorCode.name();
            }
        };

        try {
            Future<String> first = executor.submit(task);
            Future<String> second = executor.submit(task);

            List<String> results = List.of(
                    first.get(20, TimeUnit.SECONDS),
                    second.get(20, TimeUnit.SECONDS)
            );

            long successCount = results.stream()
                    .filter("SUCCESS"::equals)
                    .count();

            long failedCount = results.stream()
                    .filter("INSUFFICIENT_BALANCE"::equals)
                    .count();

            assertEquals(1, successCount);
            assertEquals(1, failedCount);

            assertBalance(senderWallet.getId(), "20000");
            assertBalance(receiverWallet.getId(), "80000");

            verify(outboxService, times(1))
                    .saveTransactionEvent(any());

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldHandleConcurrentDuplicateRequests()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CyclicBarrier barrier = new CyclicBarrier(2);

        String key = generateKey();

        TransactionCommand command =
                transferCommand("30000", key);

        Callable<TransactionResponse> task = () -> {
            barrier.await(10, TimeUnit.SECONDS);

            return transactionService.process(command);
        };

        try {
            Future<TransactionResponse> first =
                    executor.submit(task);

            Future<TransactionResponse> second =
                    executor.submit(task);

            TransactionResponse firstResponse =
                    first.get(20, TimeUnit.SECONDS);

            TransactionResponse secondResponse =
                    second.get(20, TimeUnit.SECONDS);

            assertEquals(
                    firstResponse.transactionId(),
                    secondResponse.transactionId()
            );

            assertBalance(senderWallet.getId(), "70000");
            assertBalance(receiverWallet.getId(), "30000");

            verify(outboxService, times(1))
                    .saveTransactionEvent(any());

        } finally {
            executor.shutdownNow();
        }
    }
}