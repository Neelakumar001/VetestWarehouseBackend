package com.stockmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDto {
    private Integer totalInStockCount;
    private Integer totalOutStockCount;
    private Integer availableStock;
    private List<TransactionDto> recentTransactions;
    private List<MonthlySummaryDto> monthlySummary;
    private List<EquipmentDto> equipmentList;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionDto {
        private String type; // "IN" or "OUT"
        private Long id;
        private String serialNumber;
        private String equipmentName;
        private Integer count;
        private LocalDate date;
        private String receiverName;
        private String invoiceNumber;
        private java.time.LocalDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlySummaryDto {
        private String month; // "YYYY-MM"
        private Integer inCount;
        private Integer outCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EquipmentDto {
        private String equipmentName;
        private String model;
        private String category;
        private Integer quantity;
        private String status;
    }
}
