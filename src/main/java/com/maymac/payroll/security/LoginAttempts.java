package com.maymac.payroll.security;

import java.util.*;
import java.util.function.LongSupplier;
import org.springframework.stereotype.Component;

@Component
public class LoginAttempts {
    private record Window(long start,int count) {}
    private final Map<String,Window> attempts=new LinkedHashMap<>();
    private final LongSupplier clock;
    public LoginAttempts(){this(System::currentTimeMillis);}
    LoginAttempts(LongSupplier clock){this.clock=clock;}
    // shortcut: giới hạn trong một JVM; dùng giới hạn tập trung khi chạy nhiều instance.
    public synchronized boolean begin(String ip,String username){
        long now=clock.getAsLong();String key=ip+"/"+username;
        attempts.entrySet().removeIf(e->now-e.getValue().start()>=900000);
        Window previous=attempts.get(key);
        if(previous!=null&&previous.count()>=5)return false;
        if(previous==null&&attempts.size()>=4096)attempts.remove(attempts.keySet().iterator().next());
        attempts.put(key,new Window(previous==null?now:previous.start(),previous==null?1:previous.count()+1));
        return true;
    }
    public synchronized void success(String ip,String username){attempts.remove(ip+"/"+username);}
}
