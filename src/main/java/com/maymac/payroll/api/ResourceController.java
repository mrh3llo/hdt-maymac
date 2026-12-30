package com.maymac.payroll.api;

import com.maymac.payroll.service.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ResourceController {
    private final BusinessDataService data;private final PayrollWorkflow payroll;private final SchemaCompatibility schema;
    private final WorkflowTransactions transactions;
    public ResourceController(BusinessDataService data,PayrollWorkflow payroll,SchemaCompatibility schema,WorkflowTransactions transactions){
        this.data=data;this.payroll=payroll;this.schema=schema;this.transactions=transactions;
    }
    @GetMapping("/capabilities") Object capabilities(){return schema.capabilities();}
    @GetMapping("/workspace") Object workspace(@RequestParam String page){return data.workspace(page);}
    @GetMapping("/{resource}") Object list(@PathVariable String resource){return data.list(resource);}
    @GetMapping("/{resource}/{id}") ResponseEntity<?> get(@PathVariable String resource,@PathVariable String id){
        var row=data.get(resource,id);return ResponseEntity.ok().eTag(Objects.toString(row.get("_version"))).body(row);
    }
    @PostMapping("/{resource}") ResponseEntity<?> create(@PathVariable String resource,@RequestBody Map<String,Object> body){
        return ResponseEntity.status(201).body(transactions.run(() -> data.create(resource,body)));
    }
    @PutMapping("/{resource}/{id}") Object update(@PathVariable String resource,@PathVariable String id,
            @RequestBody Map<String,Object> body,@RequestHeader(value="If-Match",required=false) String etag){
        return transactions.run(() -> data.change(resource,id,body,etag));
    }
    @DeleteMapping("/{resource}/{id}") ResponseEntity<?> delete(@PathVariable String resource,@PathVariable String id,
            @RequestHeader(value="If-Match",required=false) String etag){
        transactions.run(() -> data.delete(resource,id,etag));return ResponseEntity.noContent().build();
    }
    @PostMapping("/payrollPeriods/{id}/calculate") Object calculate(@PathVariable String id,@RequestBody(required=false) Map<String,Object> body){
        boolean confirm=body!=null&&Boolean.TRUE.equals(body.get("confirm"));
        return transactions.run(() -> payroll.calculate(id,confirm));
    }
    @PostMapping("/payrollPeriods/{id}/close") ResponseEntity<?> close(@PathVariable String id){
        transactions.run(() -> payroll.close(id));return ResponseEntity.noContent().build();
    }
}
