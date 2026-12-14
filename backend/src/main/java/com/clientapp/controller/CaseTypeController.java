package com.clientapp.controller;

import com.clientapp.dto.CaseTypeDtos.CaseTypeRequest;
import com.clientapp.dto.CaseTypeDtos.CaseTypeResponse;
import com.clientapp.service.CaseTypeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff can list case types; create, update and delete are Admin only (checked in CaseTypeService). */
@RestController
@RequestMapping("/api/case-types")
public class CaseTypeController {

    private final CaseTypeService types;

    public CaseTypeController(CaseTypeService types) {
        this.types = types;
    }

    @GetMapping
    public List<CaseTypeResponse> list() {
        return types.list();
    }

    @PostMapping
    public ResponseEntity<CaseTypeResponse> create(@Valid @RequestBody CaseTypeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(types.create(req));
    }

    @PutMapping("/{id}")
    public CaseTypeResponse update(@PathVariable Long id, @Valid @RequestBody CaseTypeRequest req) {
        return types.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        types.delete(id);
        return ResponseEntity.noContent().build();
    }
}
