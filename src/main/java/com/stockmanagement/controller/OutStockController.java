package com.stockmanagement.controller;

// OutStockController handles dispatch records

import com.stockmanagement.dto.OutStockDto;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.service.ExportService;
import com.stockmanagement.service.FileStorageService;
import com.stockmanagement.service.OutStockService;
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
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/out-stock", "/api/dispatch", "/dispatch"})
public class OutStockController {

    @Autowired
    private OutStockService outStockService;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private ExportService exportService;

    @Autowired
    private PdfService pdfService;

    @GetMapping
    public ResponseEntity<Page<OutStock>> getOutStocks(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<OutStock> outStocks = outStockService.getOutStocks(search, startDate, endDate, pageable);
        return ResponseEntity.ok(outStocks);
    }

    @GetMapping("/stats/today-count")
    public ResponseEntity<java.util.Map<String, Long>> getCreatedTodayCount() {
        long today = outStockService.getCreatedTodayCount();
        return ResponseEntity.ok(java.util.Map.of("todayCount", today));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OutStock> getOutStockById(@PathVariable @org.springframework.lang.NonNull Long id) {
        OutStock outStock = outStockService.getOutStockById(id);
        return ResponseEntity.ok(outStock);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> getDispatchPdf(@PathVariable @org.springframework.lang.NonNull Long id) {
        OutStock outStock = outStockService.getOutStockById(id);
        ByteArrayInputStream in = pdfService.generateDispatchPdf(outStock);
        InputStreamResource file = new InputStreamResource(in);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=dispatch_" + outStock.getInvoiceNumber() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file);
    }

    @PostMapping
    public ResponseEntity<OutStock> createOutStock(@Valid @RequestBody OutStockDto dto) {
        OutStock created = outStockService.createOutStock(dto);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<OutStock> updateOutStock(@PathVariable @org.springframework.lang.NonNull Long id, @Valid @RequestBody OutStockDto dto) {
        OutStock updated = outStockService.updateOutStock(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteOutStock(@PathVariable @org.springframework.lang.NonNull Long id) {
        outStockService.deleteOutStock(id);
        return ResponseEntity.ok(Map.of("message", "Out-Stock record deleted successfully"));
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(@RequestParam("image") MultipartFile file) {
        String filePath = fileStorageService.storeFile(file);
        return ResponseEntity.ok().body(Map.of("filePath", filePath));
    }

    @GetMapping("/export/excel")
    public ResponseEntity<Resource> exportToExcel(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate,
            @RequestParam(defaultValue = "date") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) throws IOException {
        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        List<OutStock> list = outStockService.getFilteredOutStocks(search, startDate, endDate, sort);
        ByteArrayInputStream in = exportService.exportOutStocksToExcel(list);
        if (in == null) {
            return ResponseEntity.internalServerError().build();
        }
        InputStreamResource file = new InputStreamResource(in);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=out_stock_records.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @GetMapping("/next-invoice")
    public ResponseEntity<java.util.Map<String, String>> getNextInvoice() {
        String prefix = "VO" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String nextInvoice = outStockService.generateNextInvoiceNumber(prefix);
        return ResponseEntity.ok(java.util.Map.of("invoiceNumber", nextInvoice));
    }
}
