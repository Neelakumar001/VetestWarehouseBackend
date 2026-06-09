package com.stockmanagement.controller;

// DashboardController manages summary and statistics views

import com.stockmanagement.dto.DashboardSummaryDto;
import com.stockmanagement.entity.InStock;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.entity.Stock;
import com.stockmanagement.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private InStockService inStockService;

    @Autowired
    private OutStockService outStockService;

    @Autowired
    private StockService stockService;


    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDto> getDashboardSummary(
            @org.springframework.web.bind.annotation.RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @org.springframework.web.bind.annotation.RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate) {
        DashboardSummaryDto summary = new DashboardSummaryDto();

        // 1. Set counts (record counts supporting date-wise filtering)
        summary.setTotalInStockCount((int) inStockService.countByDateRange(startDate, endDate));
        summary.setTotalOutStockCount((int) outStockService.countByDateRange(startDate, endDate));
        summary.setAvailableStock(stockService.getAvailableStockCount());

        // 2. Fetch lists to aggregate in Java (avoiding database-specific date functions)
        List<InStock> inStocks = inStockService.getAllInStocks();
        List<OutStock> outStocks = outStockService.getAllOutStocks();

        // 3. Compile Recent Transactions (combining and sorting by date asc)
        List<DashboardSummaryDto.TransactionDto> txs = new ArrayList<>();
        
        for (InStock in : inStocks) {
            txs.add(new DashboardSummaryDto.TransactionDto(
                    "IN", in.getId(), in.getSerialNumber(), 
                    "Incoming Goods", in.getCount(), in.getDate(), in.getReceiverName(), in.getInvoiceNumber(), in.getCreatedAt()
            ));
        }

        for (OutStock out : outStocks) {
            txs.add(new DashboardSummaryDto.TransactionDto(
                    "OUT", out.getId(), out.getSerialNumber(), 
                    out.getEquipmentName(), out.getCount(), out.getDate(), out.getReceiverName(), out.getInvoiceNumber(), out.getCreatedAt()
            ));
        }

        // Sort descending by createdAt, then by ID desc (newest first)
        txs.sort((a, b) -> {
            java.time.LocalDateTime timeA = a.getCreatedAt();
            java.time.LocalDateTime timeB = b.getCreatedAt();
            if (timeA == null && timeB == null) return b.getId().compareTo(a.getId());
            if (timeA == null) return 1;
            if (timeB == null) return -1;
            int cmp = timeB.compareTo(timeA);
            if (cmp != 0) return cmp;
            return b.getId().compareTo(a.getId());
        });

        // Take top 10 (or all if we want, but limit 10 is standard for recent logs)
        summary.setRecentTransactions(txs.stream().limit(10).collect(Collectors.toList()));

        // 4. Compile Monthly Summary (last 6 months, or historical)
        // Group IN counts by YYYY-MM
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        Map<String, Integer> inMonthly = inStocks.stream()
                .collect(Collectors.groupingBy(
                        in -> in.getDate().format(formatter),
                        Collectors.summingInt(InStock::getCount)
                ));

        // Group OUT counts by YYYY-MM
        Map<String, Integer> outMonthly = outStocks.stream()
                .collect(Collectors.groupingBy(
                        out -> out.getDate().format(formatter),
                        Collectors.summingInt(OutStock::getCount)
                ));

        // Union of all months
        Set<String> allMonths = new TreeSet<>();
        allMonths.addAll(inMonthly.keySet());
        allMonths.addAll(outMonthly.keySet());

        List<DashboardSummaryDto.MonthlySummaryDto> monthlySummaries = new ArrayList<>();
        for (String month : allMonths) {
            int ins = inMonthly.getOrDefault(month, 0);
            int outs = outMonthly.getOrDefault(month, 0);
            monthlySummaries.add(new DashboardSummaryDto.MonthlySummaryDto(month, ins, outs));
        }

        // 5. Compile Equipment List (grouped by Name, Model and Category)
        List<Stock> stocks = stockService.getAllStock();
        Map<String, DashboardSummaryDto.EquipmentDto> grouped = new HashMap<>();
        for (Stock s : stocks) {
            String modelStr = s.getModel() != null ? s.getModel().trim() : "N/A";
            String key = s.getEquipmentName().trim() + "|||" + modelStr + "|||" + (s.getCategory() != null ? s.getCategory().trim() : "NEW");
            if (grouped.containsKey(key)) {
                DashboardSummaryDto.EquipmentDto existing = grouped.get(key);
                existing.setQuantity(existing.getQuantity() + s.getQuantity());
            } else {
                grouped.put(key, new DashboardSummaryDto.EquipmentDto(
                        s.getEquipmentName(),
                        modelStr,
                        s.getCategory() != null ? s.getCategory() : "NEW",
                        s.getQuantity(),
                        ""
                ));
            }
        }
        
        List<DashboardSummaryDto.EquipmentDto> equipmentList = new ArrayList<>(grouped.values());
        for (DashboardSummaryDto.EquipmentDto eq : equipmentList) {
            String status = eq.getQuantity() > 3 ? "Available" : (eq.getQuantity() > 0 ? "Low Stock" : "Out of Stock");
            eq.setStatus(status);
        }
        
        // Sort ascending by name, then model (oldest/alphabetical first)
        equipmentList.sort((a, b) -> {
            int cmp = a.getEquipmentName().compareToIgnoreCase(b.getEquipmentName());
            if (cmp != 0) return cmp;
            return a.getModel().compareToIgnoreCase(b.getModel());
        });
        
        summary.setEquipmentList(equipmentList);

        summary.setMonthlySummary(monthlySummaries);

        return ResponseEntity.ok(summary);
    }

    @GetMapping("/available-stock")
    public ResponseEntity<List<Stock>> getAvailableStock() {
        List<Stock> available = stockService.getAllStock();
        return ResponseEntity.ok(available);
    }
}
