package com.stockmanagement.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class InStockDto {
    private Long id;
    
    private String equipmentFrom;
    private String fromLocation;
    
    @NotEmpty(message = "Delivery Type is required")
    private String deliveryType;
    private String supplierName;
    private String remarks;
    
    @NotNull(message = "Date is required")
    private LocalDate date;
    
    private String invoiceNumber;
    private String receiverName;

    // Retained as optional for backward compatibility
    private String serialNumber;
    private Integer count;
    
    private String category;

    // Retained as optional for backward compatibility
    private String equipmentName;
    private String model;

    @NotEmpty(message = "At least one equipment item is required")
    @Valid
    private List<EquipmentDetailDto> equipmentDetails;
}
