package com.maymac.payroll.service;

import org.springframework.dao.TransientDataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Bao mỗi thao tác ghi bằng một transaction và chỉ thử lại hữu hạn khi gặp lỗi
 * transient/concurrency của CSDL (deadlock, khóa tạm thời...). Không thử lại
 * phán quyết nghiệp vụ (IllegalStateException, IllegalArgumentException, 403...).
 */
@Component
public class WorkflowTransactions {

    static final int MAX_ATTEMPTS = 3;
    private final TransactionTemplate transactions;

    public WorkflowTransactions(PlatformTransactionManager manager) {
        this.transactions = new TransactionTemplate(manager);
        this.transactions.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public <T> T run(Supplier<T> action) {
        TransientDataAccessException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return transactions.execute(status -> action.get());
            } catch (TransientDataAccessException e) {
                last = e;
                if (attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                try {
                    Thread.sleep(40L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        throw last;
    }

    public void run(Runnable action) {
        run(() -> {
            action.run();
            return null;
        });
    }
}
