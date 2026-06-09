package com.stockmanagement.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EquipmentDetailDto {

    private String serialNumber;

    private java.util.List<String> serialNumbers = new java.util.ArrayList<>();

    @NotBlank(message = "Equipment name is required")
    private String equipmentName;

    private String model;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    private String type;

    private String otherTypeComment;
}
