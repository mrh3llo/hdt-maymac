package com.maymac.payroll.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class WorkflowLock {
    private final JdbcTemplate jdbc;
    public WorkflowLock(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public void acquire() {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Thao tác ghi phải nằm trong giao dịch để bảo vệ kỳ lương.");
        jdbc.execute("set local lock_timeout = '5s'");
        // shortcut: tuần tự hóa ghi cho ứng dụng nhỏ; chuyển sang khóa theo kỳ khi tải tăng.
        jdbc.queryForList("select pg_advisory_xact_lock(7152026)");
    }
}
