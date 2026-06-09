package com.stockmanagement.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_details")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "parent_type", nullable = false, length = 50)
    private String parentType; // "DISPATCH", "IN_STOCK"

    @Column(name = "serial_number", nullable = true, length = 100)
    private String serialNumber;

    @OneToMany(mappedBy = "equipmentDetail", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private java.util.List<EquipmentSerialNumber> serialNumbers = new java.util.ArrayList<>();

    @Column(name = "equipment_name", nullable = false, length = 100)
    private String equipmentName;

    @Column(length = 100)
    private String model;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "type", length = 50)
    private String type;

    @Column(name = "other_type_comment", length = 255)
    private String otherTypeComment;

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
