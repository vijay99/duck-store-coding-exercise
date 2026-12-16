package com.digitalharbor.duckstore.warehouse;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "api_idempotency")
public class IdempotencyRecord {
    @Id
    @Column(name = "idempotency_key", length = 128, nullable = false)
    private String idempotencyKey;
    @Column(name = "request_hash", length = 64, nullable = false)
    private String requestHash;
    @Lob
    @Column(name = "response_json")
    private String responseJson;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    protected IdempotencyRecord() { }
    public IdempotencyRecord(String key, String hash) {
        this.idempotencyKey = key; this.requestHash = hash; this.createdAt = Instant.now();
    }
    public String getRequestHash() { return requestHash; }
    public String getResponseJson() { return responseJson; }
    public void complete(String json) { this.responseJson = json; }
}
