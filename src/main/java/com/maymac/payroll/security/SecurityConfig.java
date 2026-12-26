package com.maymac.payroll.security;

import java.util.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.context.*;
import org.springframework.security.web.csrf.*;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwords() { return new BCryptPasswordEncoder(12); }
    @Bean UserDetailsService users(JdbcTemplate jdbc) {
        return username -> {
            var users=jdbc.query("select ten_dang_nhap,mat_khau_hash,vai_tro,trang_thai_hoat_dong from tai_khoan where ten_dang_nhap=?",
                (rs,i)->User.withUsername(rs.getString(1)).password(rs.getString(2)).roles(rs.getString(3)).disabled(!rs.getBoolean(4)).build(),username);
            if (users.size()!=1) throw new UsernameNotFoundException("Thông tin đăng nhập không hợp lệ.");
            return users.get(0);
        };
    }
    @Bean AuthenticationManager authentication(UserDetailsService users, PasswordEncoder passwords) {
        DaoAuthenticationProvider provider=new DaoAuthenticationProvider();
        provider.setUserDetailsService(users); provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }
    @Bean SecurityContextRepository contexts() { return new HttpSessionSecurityContextRepository(); }
    @Bean CsrfTokenRepository tokens() {
        HttpSessionCsrfTokenRepository repository=new HttpSessionCsrfTokenRepository();
        repository.setHeaderName("X-CSRF-TOKEN"); return repository;
    }
    @Bean CorsConfigurationSource cors(@Value("${app.allowed-origins}") String configured) {
        var config=new CorsConfiguration();
        var origins=Arrays.stream(configured.split(",")).map(String::trim).filter(s->!s.isEmpty()).toList();
        if (origins.isEmpty() || origins.stream().anyMatch(s->s.contains("*") || !s.matches("https?://[^/]+")))
            throw new IllegalArgumentException("CORS cần origin chính xác, không chứa đường dẫn hoặc wildcard.");
        config.setAllowedOrigins(origins); config.setAllowCredentials(true);
        config.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type","X-CSRF-TOKEN","If-Match"));
        config.setExposedHeaders(List.of("ETag")); config.setMaxAge(600L);
        var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",config); return source;
    }
    @Bean SecurityFilterChain security(HttpSecurity http, SecurityContextRepository contexts,
                                      CsrfTokenRepository tokens, AccountAccess access, CorsConfigurationSource cors) throws Exception {
        var handler=new CsrfTokenRequestAttributeHandler();
        http.cors(c->c.configurationSource(cors))
            .csrf(c->c.csrfTokenRepository(tokens).csrfTokenRequestHandler(handler))
            .securityContext(c->c.securityContextRepository(contexts).requireExplicitSave(true))
            .sessionManagement(c->c.sessionFixation(f->f.changeSessionId()))
            .authorizeHttpRequests(c->c
                .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
                .requestMatchers("/api/v1/auth/csrf","/api/v1/auth/login","/api/v1/health","/error").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(c->c
                .authenticationEntryPoint((q,s,e)->json(s,401,"Vui lòng đăng nhập hoặc phiên đã hết hạn."))
                .accessDeniedHandler((q,s,e)->json(s,403,"Không có quyền hoặc CSRF token không hợp lệ.")))
            .logout(c->c.logoutUrl("/api/v1/auth/logout").invalidateHttpSession(true).clearAuthentication(true)
                .deleteCookies("JSESSIONID").logoutSuccessHandler((q,s,a)->s.setStatus(204)))
            .addFilterAfter(new OncePerRequestFilter() {
                protected void doFilterInternal(HttpServletRequest q,HttpServletResponse s,FilterChain chain) throws ServletException,IOException {
                    var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                    if (auth!=null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
                        try {
                            var actor=access.find(auth.getName());
                            if (auth.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_"+actor.role())))
                                throw new IllegalStateException();
                        } catch (org.springframework.dao.DataAccessException e) {
                            json(s,503,"Chưa truy cập được cơ sở dữ liệu. Vui lòng thử lại."); return;
                        } catch (RuntimeException e) {
                            org.springframework.security.core.context.SecurityContextHolder.clearContext();
                            if (q.getSession(false)!=null) q.getSession(false).invalidate();
                            json(s,401,"Tài khoản bị khóa, đổi quyền hoặc phiên không còn hợp lệ."); return;
                        }
                    }
                    chain.doFilter(q,s);
                }
            },SecurityContextHolderFilter.class);
        return http.build();
    }
    static void json(HttpServletResponse response,int status,String text) throws IOException {
        response.setStatus(status);response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\""+text+"\"}");
    }
}
