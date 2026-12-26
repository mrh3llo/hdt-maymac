package com.maymac.payroll.api;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
    private final JdbcTemplate db;
    public HealthController(JdbcTemplate db){this.db=db;}
    @GetMapping("/api/v1/health")
    ResponseEntity<?> health(){
        try{db.queryForObject("select 1",Integer.class);return ResponseEntity.ok(Map.of("status","UP"));}
        catch(org.springframework.dao.DataAccessException e){return ResponseEntity.status(503).body(Map.of("status","DOWN"));}
    }
}
