package com.stockmanagement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class OutStockDto {
    private Long id;

    @NotBlank(message = "Purpose is required")
    private String purpose;

    private String dispatchedBy;
    private String destination;
    private String remarks;
    private String destinationLocation;
    private String transportMode;
    private String vehicleNumber;
    private String createdBy;

    // Retained as optional for backward compatibility
    private String equipmentName;
    private String serialNumber;
    private String model;

    private String fromLocation;
    private String toLocation;
    private String receiverName;
    private String deliveryType;
    private String comments;
    private String driverName;
    private String driverNumber;
    private String invoiceNumber;

    // Retained as optional for backward compatibility
    private Integer count;

    private String equipmentImagePath;

    @NotNull(message = "Date is required")
    private LocalDate date;

    @NotEmpty(message = "At least one equipment item is required")
    @Valid
    private List<EquipmentDetailDto> equipmentDetails;
}
