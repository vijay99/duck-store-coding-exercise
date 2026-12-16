package com.digitalharbor.duckstore.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ducks", uniqueConstraints = @UniqueConstraint(
        name = "uk_duck_variant", columnNames = {"color", "size", "price"}))
public class Duck {
    @Id
    @UuidGenerator
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, updatable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Color color;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Size size;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private boolean deleted;

    protected Duck() { }

    public Duck(Color color, Size size, BigDecimal price, int quantity) {
        this.color = color;
        this.size = size;
        this.price = price;
        this.quantity = quantity;
        this.deleted = false;
    }

    public UUID getId() { return id; }
    public Color getColor() { return color; }
    public Size getSize() { return size; }
    public BigDecimal getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public boolean isDeleted() { return deleted; }

    public void updateCommercials(BigDecimal newPrice, int newQuantity) {
        this.price = newPrice;
        this.quantity = newQuantity;
    }

    public void softDelete() { this.deleted = true; }
    public void revive() { this.deleted = false; }
}
