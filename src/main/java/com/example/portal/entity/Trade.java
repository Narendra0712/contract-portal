package com.example.portal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * One trade line of a contract note. The getters (getSymbol, getSide, getQuantity,
 * getPrice, getAmount) are what the JasperReports bean data source reads.
 */
@Entity
@Table(name = "trades")
public class Trade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Column(nullable = false, length = 40)
    private String symbol;

    @Column(nullable = false, length = 4)
    private String side;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal price;

    protected Trade() {
    }

    public Trade(Contract contract, String symbol, String side, int quantity, BigDecimal price) {
        this.contract = contract;
        this.symbol = symbol;
        this.side = side;
        this.quantity = quantity;
        this.price = price;
    }

    public Long getId() { return id; }
    public String getSymbol() { return symbol; }
    public String getSide() { return side; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getPrice() { return price; }

    /** Derived value (not a column): price x quantity. */
    public BigDecimal getAmount() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
