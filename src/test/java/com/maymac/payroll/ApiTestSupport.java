package com.maymac.payroll;

import com.fasterxml.jackson.databind.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.junit.jupiter.api.Assertions.*;

abstract class ApiTestSupport {
    static final String ORIGIN="https://kquoc-project.free.je";
    static String database;
    static String password;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    static void database(DynamicPropertyRegistry registry,boolean seed) throws Exception {database(registry,seed,null);}
    /** Đọc schema live đóng băng đúng lịch sử Git (d214d39), không chỉnh sửa artifact. */
    static String frozenSchema() throws Exception {
        var git=new ProcessBuilder("git","show","d214d39:supabase/schema.sql").redirectErrorStream(true).start();
        String sql=new String(git.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        if(git.waitFor()!=0||!sql.contains("create table"))throw new IllegalStateException("Không đọc được schema lịch sử bất biến.");
        return sql;
    }
    static void databaseFrozen(DynamicPropertyRegistry registry,boolean seed) throws Exception {
        database(registry,seed,frozenSchema());
    }
    static void database(DynamicPropertyRegistry registry,boolean seed,String historicalSchema) throws Exception {
        Properties env=new Properties();
        try(var reader=Files.newBufferedReader(Path.of("postgres-test.env"),StandardCharsets.UTF_8)){env.load(reader);}
        password=env.getProperty("POSTGRES_PASSWORD");
        database="maymac_api_"+UUID.randomUUID().toString().replace("-","");
        try(var owner=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/payroll_test","postgres",password)){
            try(var s=owner.createStatement()){
                s.execute("do $$ begin if not exists(select 1 from pg_roles where rolname='anon') then create role anon nologin; end if; if not exists(select 1 from pg_roles where rolname='authenticated') then create role authenticated nologin; end if; end $$;");
                s.execute("create database "+database);
            }
        }
        try(var owner=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55432/"+database,"postgres",password)){
            for(String file:seed?List.of("schema.sql","seed.sql","tests/schema-check.sql","tests/seed-check.sql"):List.of("schema.sql","tests/schema-check.sql")){
                try(var stream=ApiPostgresTest.class.getResourceAsStream("/db/"+file);var statement=owner.createStatement()){
                    assertNotNull(stream,file);
                    statement.execute(file.equals("schema.sql")&&historicalSchema!=null?historicalSchema:new String(stream.readAllBytes(),StandardCharsets.UTF_8));
                    while(statement.getMoreResults()||statement.getUpdateCount()!=-1){}
                }
            }
            try(var s=owner.createStatement()){
                s.execute("alter role payroll_backend login password '"+password.replace("'","''")+"'");
            }
        }
        registry.add("spring.datasource.url",()->"jdbc:postgresql://127.0.0.1:55432/"+database);
        registry.add("spring.datasource.username",()->"payroll_backend");
        registry.add("spring.datasource.password",()->password);
        registry.add("spring.config.import",()->"optional:classpath:unused.properties");
        registry.add("app.allowed-origins",()->ORIGIN);
        registry.add("server.servlet.session.cookie.secure",()->"true");
    }
    /** Dùng lại đúng CSDL đã tạo để mô phỏng khởi động lại ứng dụng giữa nháp và chốt. */
    static void useExisting(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",()->"jdbc:postgresql://127.0.0.1:55432/"+database);
        registry.add("spring.datasource.username",()->"payroll_backend");
        registry.add("spring.datasource.password",()->password);
        registry.add("spring.config.import",()->"optional:classpath:unused.properties");
        registry.add("app.allowed-origins",()->ORIGIN);
        registry.add("server.servlet.session.cookie.secure",()->"true");
    }
    record Client(MockHttpSession session,String csrf) {}
    Client login(String username) throws Exception {
        var bootstrap=mvc.perform(get("/api/v1/auth/csrf").secure(true).header("Origin",ORIGIN)).andReturn();
        assertEquals(200,bootstrap.getResponse().getStatus());
        String csrf=json.readTree(bootstrap.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("csrf_token").asText();
        var session=(MockHttpSession)bootstrap.getRequest().getSession(false);
        var result=mvc.perform(post("/api/v1/auth/login").secure(true).session(session).header("Origin",ORIGIN)
                .header("X-CSRF-TOKEN",csrf).contentType("application/json")
                .content(json.writeValueAsString(Map.of("username",username,"password","MayMac@Test2026!")))).andReturn();
        assertEquals(200,result.getResponse().getStatus(),result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return new Client((MockHttpSession)result.getRequest().getSession(false),
                json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("csrf_token").asText());
    }
    MvcResult call(Client c,String method,String path,Object body,String version)throws Exception{
        var builder=switch(method){case "POST"->post(path);case "PUT"->put(path);case "DELETE"->delete(path);default->get(path);};
        builder.secure(true).session(c.session()).header("Origin",ORIGIN).header("X-CSRF-TOKEN",c.csrf());
        if(version!=null)builder.header("If-Match",version);
        if(body!=null)builder.contentType("application/json").content(json.writeValueAsString(body));
        return mvc.perform(builder).andReturn();
    }
    JsonNode success(MvcResult result,int status)throws Exception{
        assertEquals(status,result.getResponse().getStatus(),result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8).isBlank()?json.nullNode():json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
