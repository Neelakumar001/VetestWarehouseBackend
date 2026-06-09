package com.stockmanagement.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "out_stock")
@Data
@NoArgsConstructor
@AllArgsConstructor
@org.hibernate.annotations.SQLRestriction("deleted_at IS NULL")
public class OutStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    @Column(name = "destination_location", length = 100)
    private String destinationLocation;

    @Column(name = "transport_mode", length = 100)
    private String transportMode;

    @Column(name = "vehicle_number", length = 100)
    private String vehicleNumber;

    @Column(name = "purpose", nullable = false)
    private String purpose;

    @Column(name = "dispatched_by", length = 100)
    private String dispatchedBy;

    @Column(name = "destination", length = 100)
    private String destination;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @Column(name = "equipment_name", length = 100)
    private String equipmentName;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Column(length = 100)
    private String model;

    @Column(name = "from_location", length = 100)
    private String fromLocation;

    @Column(name = "to_location", length = 100)
    private String toLocation;

    @Column(name = "receiver_name", length = 100)
    private String receiverName;

    @Column(name = "delivery_type", length = 50)
    private String deliveryType;

    @Column(name = "comments", length = 1000)
    private String comments;

    @Column(name = "driver_name", length = 100)
    private String driverName;

    @Column(name = "driver_number", length = 50)
    private String driverNumber;

    @Column(name = "invoice_number", length = 100)
    private String invoiceNumber;

    @Column
    private Integer count;

    @Column(name = "equipment_image_path", length = 255)
    private String equipmentImagePath;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "parent_id", referencedColumnName = "id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    @org.hibernate.annotations.SQLRestriction("parent_type = 'DISPATCH'")
    private java.util.List<EquipmentDetail> equipmentDetails = new java.util.ArrayList<>();

    @Column(length = 50)
    private String category = "NEW";

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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
