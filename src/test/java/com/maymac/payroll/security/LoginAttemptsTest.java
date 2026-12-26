package com.maymac.payroll.security;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptsTest {
    @Test void failedAttemptsBlockOnlyMatchingIpAndAccount(){
        var limit=new LoginAttempts(()->0);
        for(int i=0;i<5;i++)assertTrue(limit.begin("ip","nv"));
        assertFalse(limit.begin("ip","nv"));
        assertTrue(limit.begin("other","nv"));assertTrue(limit.begin("ip","other"));
    }
    @Test void successfulLoginResetsAttempts(){
        var limit=new LoginAttempts(()->0);
        for(int i=0;i<5;i++)assertTrue(limit.begin("ip","nv"));
        limit.success("ip","nv");assertTrue(limit.begin("ip","nv"));
    }
    @Test void windowExpiresAfterFifteenMinutes(){
        var time=new AtomicLong();var limit=new LoginAttempts(time::get);
        for(int i=0;i<5;i++)limit.begin("ip","nv");
        time.set(899999);assertFalse(limit.begin("ip","nv"));
        time.set(900000);assertTrue(limit.begin("ip","nv"));
    }
}
