package com.digitalharbor.duckstore.api;

import com.digitalharbor.duckstore.api.dto.StoreDtos.*;
import com.digitalharbor.duckstore.store.StoreQuoteOperations;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/store")
public class StoreController {
    private final StoreQuoteOperations storeQuoteOperations;
    public StoreController(StoreQuoteOperations storeQuoteOperations) { this.storeQuoteOperations = storeQuoteOperations; }
    @PostMapping("/quote")
    public QuoteResponse quote(@Valid @RequestBody QuoteRequest request) {
        return storeQuoteOperations.quote(request);
    }
}
