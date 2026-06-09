package com.stockmanagement.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "in_stock")
@Data
@NoArgsConstructor
@AllArgsConstructor
@org.hibernate.annotations.SQLRestriction("deleted_at IS NULL")
public class InStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "equipment_from", length = 100)
    private String equipmentFrom;

    @Column(name = "from_location", length = 100)
    private String fromLocation;

    @Column(name = "delivery_type", length = 50, nullable = false, columnDefinition = "varchar(50) default 'Transport'")
    private String deliveryType = "Transport";

    @Column(name = "supplier_name", length = 100)
    private String supplierName;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "invoice_number", length = 100)
    private String invoiceNumber;

    @Column(name = "receiver_name", length = 100)
    private String receiverName;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Column
    private Integer count;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "parent_id", referencedColumnName = "id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    @org.hibernate.annotations.SQLRestriction("parent_type = 'IN_STOCK'")
    private java.util.List<EquipmentDetail> equipmentDetails = new java.util.ArrayList<>();

    @Column(length = 50)
    private String category = "NEW";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;


    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
