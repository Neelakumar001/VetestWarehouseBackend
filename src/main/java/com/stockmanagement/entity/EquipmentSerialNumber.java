package com.stockmanagement.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "equipment_serial_numbers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentSerialNumber {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private EquipmentDetail equipmentDetail;

    @Column(name = "serial_number", nullable = false, length = 100)
    private String serialNumber;
}
