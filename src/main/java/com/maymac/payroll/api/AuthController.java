package com.maymac.payroll.api;

import java.util.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.bind.annotation.*;
import com.maymac.payroll.security.AccountAccess;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthenticationManager manager;
    private final SecurityContextRepository contexts;
    private final CsrfTokenRepository tokens;
    private final AccountAccess access;
    private final com.maymac.payroll.security.LoginAttempts attempts;
    public AuthController(AuthenticationManager manager,SecurityContextRepository contexts,CsrfTokenRepository tokens,AccountAccess access,com.maymac.payroll.security.LoginAttempts attempts) {
        this.manager=manager;this.contexts=contexts;this.tokens=tokens;this.access=access;this.attempts=attempts;
    }
    public record Login(@NotBlank @Size(max=50) String username,@NotBlank @Size(max=128) String password) {}
    @GetMapping("/csrf")
    Map<String,String> csrf(CsrfToken token) { return Map.of("csrf_token",token.getToken()); }
    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody Login login,HttpServletRequest request,HttpServletResponse response) {
        if(!attempts.begin(request.getRemoteAddr(),login.username()))return ResponseEntity.status(429).body(Map.of("message","Đăng nhập sai quá nhiều lần. Vui lòng thử lại sau 15 phút."));
        try {
            Authentication auth=manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(login.username(),login.password()));
            attempts.success(request.getRemoteAddr(),login.username());
            request.getSession(true);request.changeSessionId();
            var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);contexts.saveContext(context,request,response);
            tokens.saveToken(null,request,response);
            var token=tokens.generateToken(request);tokens.saveToken(token,request,response);
            return ResponseEntity.ok(identity(access.current(),token));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401).body(Map.of("message","Tên đăng nhập, mật khẩu không đúng hoặc tài khoản đã bị khóa."));
        }
    }
    @GetMapping("/session")
    Map<String,Object> session(CsrfToken token) { return identity(access.current(),token); }
    private Map<String,Object> identity(AccountAccess.Actor actor,CsrfToken token) {
        var dto=actor.dto();dto.put("csrf_token",token.getToken());return dto;
    }
}
