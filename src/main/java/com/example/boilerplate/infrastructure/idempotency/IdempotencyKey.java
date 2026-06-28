package com.example.boilerplate.infrastructure.idempotency;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("idempotency_keys")
public class IdempotencyKey {

    @Id
    private Long id;

    @Column("idempotency_key")
    private String key;

    @CreatedDate
    @Column("created_at")
    private LocalDateTime createdAt;

    public IdempotencyKey() {}

    public IdempotencyKey(String key) {
        this.key = key;
    }

    public Long getId() { return id; }
    public String getKey() { return key; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
