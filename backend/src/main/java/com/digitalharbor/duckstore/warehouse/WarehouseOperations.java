package com.digitalharbor.duckstore.warehouse;
import com.digitalharbor.duckstore.api.dto.WarehouseDtos.*;
public interface WarehouseOperations {
    PageResponse<DuckResponse> list(int page, int size);
    DuckResponse add(AddDuckRequest request, String idempotencyKey);
    DuckResponse edit(java.util.UUID id, EditDuckRequest request);
    void delete(java.util.UUID id);
}
