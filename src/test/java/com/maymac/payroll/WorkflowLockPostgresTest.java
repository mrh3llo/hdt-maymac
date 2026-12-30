package com.maymac.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named="maymac.postgres.tests",matches="true")
class WorkflowLockPostgresTest extends ApiTestSupport {
    @DynamicPropertySource static void props(DynamicPropertyRegistry registry) throws Exception {
        databaseFrozen(registry,true);
    }
    @Autowired DataSource connections;

    @Test void retryRollsBackEntireTransactionAndBusinessErrorsAreNotRetried() {
        var tx=new com.maymac.payroll.service.WorkflowTransactions(new org.springframework.jdbc.datasource.DataSourceTransactionManager(connections));
        var mutex=new com.maymac.payroll.service.WorkflowLock(db);
        String key="TY_LE_BHXH_NLD";
        var before=db.queryForObject("select gia_tri_tham_so from cau_hinh_chinh_sach where ma_cau_hinh=?",java.math.BigDecimal.class,key);
        var attempts=new java.util.concurrent.atomic.AtomicInteger();
        try {
            tx.run(() -> {
                mutex.acquire();
                db.update("update cau_hinh_chinh_sach set gia_tri_tham_so=gia_tri_tham_so+1 where ma_cau_hinh=?",key);
                if (attempts.incrementAndGet()<3) throw new org.springframework.dao.CannotAcquireLockException("kiểm thử transient");
            });
            assertEquals(3,attempts.get());
            var after=db.queryForObject("select gia_tri_tham_so from cau_hinh_chinh_sach where ma_cau_hinh=?",java.math.BigDecimal.class,key);
            assertEquals(0,before.add(java.math.BigDecimal.ONE).compareTo(after));
            attempts.set(0);
            assertThrows(IllegalStateException.class,() -> tx.run(() -> {
                mutex.acquire(); attempts.incrementAndGet();
                db.update("update cau_hinh_chinh_sach set gia_tri_tham_so=gia_tri_tham_so+1 where ma_cau_hinh=?",key);
                throw new IllegalStateException("nghiệp vụ không được retry");
            }));
            assertEquals(1,attempts.get());
            assertEquals(0,after.compareTo(db.queryForObject("select gia_tri_tham_so from cau_hinh_chinh_sach where ma_cau_hinh=?",java.math.BigDecimal.class,key)));
            attempts.set(0);
            assertThrows(org.springframework.dao.CannotAcquireLockException.class,() -> tx.run(() -> {
                mutex.acquire(); attempts.incrementAndGet();
                db.update("update cau_hinh_chinh_sach set gia_tri_tham_so=gia_tri_tham_so+1 where ma_cau_hinh=?",key);
                throw new org.springframework.dao.CannotAcquireLockException("kiểm thử hết số lần retry");
            }));
            assertEquals(3,attempts.get());
            assertEquals(0,after.compareTo(db.queryForObject("select gia_tri_tham_so from cau_hinh_chinh_sach where ma_cau_hinh=?",java.math.BigDecimal.class,key)));
        } finally { db.update("update cau_hinh_chinh_sach set gia_tri_tham_so=? where ma_cau_hinh=?",before,key); }
    }

    @Test void everyMutationWaitsForDatabaseCoordinatorIncludingInsertDeleteAndScopeChanges() throws Exception {
        var admin=login("test_admin");
        var worker=Executors.newSingleThreadExecutor();
        try {
            for (String resource : List.of("attendance","productionSlips","employees","employeeAllowances",
                    "policy","operations","accounts","requests","attendanceLocks","payrollPeriods",
                    "departments","allowances","products","salaryHistory","shifts")) {
                for (String method : List.of("POST","PUT","DELETE")) {
                    try (var external=connections.getConnection()) {
                        external.setAutoCommit(false);
                        try (var statement=external.createStatement()) { statement.execute("select pg_advisory_xact_lock(7152026)"); }
                        String route="/api/v1/"+resource+(method.equals("POST")?"":"/not-existing");
                        var request=worker.submit(() -> call(admin,method,route,Map.of("unexpected_field",1),"0").getResponse().getStatus());
                        boolean waiting=false;
                        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
                        while (System.nanoTime()<deadline) {
                            if (db.queryForObject("select count(*) from pg_locks where locktype='advisory' and not granted and database=(select oid from pg_database where datname=current_database())",Integer.class)>0) { waiting=true; break; }
                            Thread.sleep(10);
                        }
                        assertTrue(waiting,method+" "+resource+" không chờ khóa CSDL");
                        assertFalse(request.isDone());
                        external.rollback();
                        int status=request.get(10,TimeUnit.SECONDS);
                        assertTrue(status>=400 && status<500,method+" "+resource+" status="+status);
                    }
                }
            }
        } finally { worker.shutdownNow(); }
    }
}
