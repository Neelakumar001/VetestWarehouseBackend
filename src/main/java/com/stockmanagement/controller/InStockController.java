package com.stockmanagement.controller;

import com.stockmanagement.dto.InStockDto;
import com.stockmanagement.entity.InStock;
import com.stockmanagement.service.ExportService;
import com.stockmanagement.service.InStockService;
import com.stockmanagement.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping({"/api/in-stock", "/api/incoming-stock", "/in-stock", "/incoming-stock"})
public class InStockController {

    @Autowired
    private InStockService inStockService;

    @Autowired
    private ExportService exportService;

    @Autowired
    private PdfService pdfService;

    @GetMapping
    public ResponseEntity<Page<InStock>> getInStocks(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<InStock> inStocks = inStockService.getInStocks(search, startDate, endDate, pageable);
        return ResponseEntity.ok(inStocks);
    }

    @GetMapping("/stats/today-count")
    public ResponseEntity<Map<String, Long>> getCreatedTodayCount() {
        long today = inStockService.getCreatedTodayCount();
        return ResponseEntity.ok(Map.of("todayCount", today));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InStock> getInStockById(@PathVariable @org.springframework.lang.NonNull Long id) {
        InStock inStock = inStockService.getInStockById(id);
        return ResponseEntity.ok(inStock);
    }

    @PostMapping
    public ResponseEntity<InStock> createInStock(@Valid @RequestBody InStockDto dto) {
        InStock created = inStockService.createInStock(dto);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<InStock> updateInStock(@PathVariable @org.springframework.lang.NonNull Long id, @Valid @RequestBody InStockDto dto) {
        InStock updated = inStockService.updateInStock(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteInStock(@PathVariable @org.springframework.lang.NonNull Long id) {
        inStockService.deleteInStock(id);
        return ResponseEntity.ok(Map.of("message", "In-Stock record deleted successfully"));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> getInStockPdf(@PathVariable @org.springframework.lang.NonNull Long id) {
        InStock inStock = inStockService.getInStockById(id);
        ByteArrayInputStream in = pdfService.generateInStockPdf(inStock);
        InputStreamResource file = new InputStreamResource(in);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=in_stock_receipt_" + inStock.getInvoiceNumber() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file);
    }

    @GetMapping("/export/excel")
    public ResponseEntity<Resource> exportToExcel(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) throws IOException {
        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        List<InStock> list = inStockService.getFilteredInStocks(search, startDate, endDate, sort);
        ByteArrayInputStream in = exportService.exportInStocksToExcel(list);
        if (in == null) {
            return ResponseEntity.internalServerError().build();
        }
        InputStreamResource file = new InputStreamResource(in);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=in_stock_records.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @GetMapping("/next-invoice")
    public ResponseEntity<java.util.Map<String, String>> getNextInvoice() {
        String prefix = "VI" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String nextInvoice = inStockService.generateNextInvoiceNumber(prefix);
        return ResponseEntity.ok(java.util.Map.of("invoiceNumber", nextInvoice));
    }
}
