package com.digitalharbor.duckstore.api;

import com.digitalharbor.duckstore.api.dto.WarehouseDtos.*;
import com.digitalharbor.duckstore.warehouse.WarehouseOperations;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/ducks")
public class WarehouseController {
    private final WarehouseOperations warehouseOperations;
    public WarehouseController(WarehouseOperations warehouseOperations) {
        this.warehouseOperations = warehouseOperations;
    }

    @GetMapping
    public PageResponse<DuckResponse> list(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return warehouseOperations.list(page, size);
    }

    @PostMapping
    public ResponseEntity<DuckResponse> add(@Valid @RequestBody AddDuckRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.OK).body(warehouseOperations.add(request, idempotencyKey));
    }

    @PutMapping("/{id}")
    public DuckResponse edit(@PathVariable UUID id, @Valid @RequestBody EditDuckRequest request) {
        return warehouseOperations.edit(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { warehouseOperations.delete(id); }
}
