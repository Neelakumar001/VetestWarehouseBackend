package com.stockmanagement.service;

import com.stockmanagement.dto.OutStockDto;
import com.stockmanagement.dto.EquipmentDetailDto;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.entity.EquipmentDetail;
import com.stockmanagement.entity.EquipmentSerialNumber;
import com.stockmanagement.exception.ResourceNotFoundException;
import com.stockmanagement.exception.BadRequestException;
import com.stockmanagement.repository.OutStockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class OutStockService {

    @Autowired
    private OutStockRepository outStockRepository;

    @Autowired
    private StockService stockService;

    @Autowired
    private AuditLogService auditLogService;

    public List<OutStock> getAllOutStocks() {
        return outStockRepository.findAll();
    }

    public Page<OutStock> getOutStocks(
            String search,
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            @org.springframework.lang.NonNull Pageable pageable) {
        return outStockRepository.findFilteredOutStocksPage(
                search == null || search.trim().isEmpty() ? null : search,
                startDate,
                endDate,
                pageable
        );
    }

    public java.util.List<OutStock> getFilteredOutStocks(
            String search,
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            org.springframework.data.domain.Sort sort) {
        return outStockRepository.findFilteredOutStocks(
                search == null || search.trim().isEmpty() ? null : search,
                startDate,
                endDate,
                sort
        );
    }

    public OutStock getOutStockById(@org.springframework.lang.NonNull Long id) {
        return outStockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Out-Stock record not found with id: " + id));
    }

    public long countByDateRange(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        return outStockRepository.countByDateRange(startDate, endDate);
    }

    public long getCreatedTodayCount() {
        return outStockRepository.countByDate(java.time.LocalDate.now());
    }

    public Integer getTotalOutStockCount() {
        return outStockRepository.sumTotalOutStock();
    }

    public String generateNextInvoiceNumber(String prefix) {
        String maxInvoice = outStockRepository.findMaxInvoiceNumberWithPrefix(prefix);
        int nextSeq = 1;
        if (maxInvoice != null && maxInvoice.length() >= prefix.length()) {
            String seqStr = maxInvoice.substring(prefix.length());
            try {
                nextSeq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                // Ignore, fallback to 1
            }
        }
        return prefix + String.format("%02d", nextSeq);
    }

    private String getCurrentUsername() {
        String username = "SYSTEM";
        Object principal = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (principal != null && org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().isAuthenticated()) {
            Object userDetails = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (userDetails instanceof org.springframework.security.core.userdetails.UserDetails) {
                username = ((org.springframework.security.core.userdetails.UserDetails) userDetails).getUsername();
            } else if (userDetails instanceof String) {
                username = (String) userDetails;
            }
        }
        return username;
    }

    private boolean isAdminUser() {
        Object principal = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (principal instanceof org.springframework.security.core.Authentication) {
            org.springframework.security.core.Authentication auth = (org.springframework.security.core.Authentication) principal;
            return auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        }
        return false;
    }

    private void checkWritePermission(String createdBy) {
        String loggedInUser = getCurrentUsername();
        if (isAdminUser()) {
            return;
        }
        if (createdBy == null || !createdBy.equals(loggedInUser)) {
            throw new org.springframework.security.access.AccessDeniedException("You do not have permission to edit/delete this record");
        }
    }

    @Transactional
    public OutStock createOutStock(OutStockDto dto) {
        // 1. Validate stock for all items
        if (dto.getEquipmentDetails() != null) {
            List<String> seenSerials = new ArrayList<>();
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                List<String> sns = detailDto.getSerialNumbers();
                if ((sns == null || sns.isEmpty()) && detailDto.getSerialNumber() != null && !detailDto.getSerialNumber().trim().isEmpty()) {
                    sns = List.of(detailDto.getSerialNumber().trim());
                }

                if (sns == null || sns.isEmpty()) {
                    throw new BadRequestException("At least one serial number is required.");
                }

                if (detailDto.getQuantity() == null || !detailDto.getQuantity().equals(sns.size())) {
                    throw new BadRequestException("Quantity (" + detailDto.getQuantity() + ") must match the number of serial numbers (" + sns.size() + ") for equipment: " + detailDto.getEquipmentName());
                }

                for (String sn : sns) {
                    if (sn == null || sn.trim().isEmpty()) {
                        throw new BadRequestException("Serial number is required.");
                    }
                    String trimmedSn = sn.trim();
                    String snLower = trimmedSn.toLowerCase();
                    if (seenSerials.contains(snLower)) {
                        throw new BadRequestException("Duplicate Serial Number: '" + trimmedSn + "' entered in multiple rows.");
                    }
                    seenSerials.add(snLower);

                    // Fetch stock item by serial number
                    com.stockmanagement.entity.Stock stock = stockService.findBySerialNumber(trimmedSn)
                            .orElseThrow(() -> new BadRequestException("Serial Number '" + trimmedSn + "' does not exist in stock."));

                    // Verify that equipment name and model match
                    if (!stock.getEquipmentName().equalsIgnoreCase(detailDto.getEquipmentName()) ||
                        (stock.getModel() != null && detailDto.getModel() != null && !stock.getModel().equalsIgnoreCase(detailDto.getModel()))) {
                        throw new BadRequestException("Serial Number '" + trimmedSn + "' does not match the selected Equipment Name and Model.");
                    }

                    // Verify "Other" type comments
                    if ("Other".equalsIgnoreCase(detailDto.getType()) && (detailDto.getOtherTypeComment() == null || detailDto.getOtherTypeComment().trim().isEmpty())) {
                        throw new BadRequestException("Comments are required when Type is Other.");
                    }

                    if (stock.getQuantity() < 1) {
                        throw new BadRequestException("Serial Number '" + trimmedSn + "' is out of stock.");
                    }
                }
            }
        }

        OutStock outStock = new OutStock();
        outStock.setFromLocation(dto.getFromLocation());
        outStock.setToLocation(dto.getToLocation());
        outStock.setReceiverName(dto.getReceiverName());
        outStock.setDeliveryType(dto.getDeliveryType());
        outStock.setComments(dto.getComments());
        if ("Transport".equalsIgnoreCase(dto.getDeliveryType())) {
            if (dto.getVehicleNumber() == null || dto.getVehicleNumber().trim().isEmpty()) {
                throw new BadRequestException("Vehicle Number is required when Delivery Type is Transport.");
            }
            if (dto.getDriverName() == null || dto.getDriverName().trim().isEmpty()) {
                throw new BadRequestException("Driver Name is required when Delivery Type is Transport.");
            }
            outStock.setVehicleNumber(dto.getVehicleNumber());
            outStock.setDriverName(dto.getDriverName());
            outStock.setDriverNumber(dto.getDriverNumber());
        } else {
            outStock.setVehicleNumber(null);
            outStock.setDriverName(null);
            outStock.setDriverNumber(null);
        }
        outStock.setPurpose(dto.getPurpose());
        outStock.setDispatchedBy(dto.getDispatchedBy());
        outStock.setDestination(dto.getDestination());
        outStock.setRemarks(dto.getRemarks());
        outStock.setDestinationLocation(dto.getDestinationLocation());
        outStock.setTransportMode(dto.getTransportMode());
        outStock.setCreatedBy(getCurrentUsername());
        outStock.setUpdatedBy(getCurrentUsername());
        
        if (dto.getInvoiceNumber() != null && !dto.getInvoiceNumber().trim().isEmpty()) {
            outStock.setInvoiceNumber(dto.getInvoiceNumber());
        } else {
            String prefix = "VO" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
            String nextInvoice = generateNextInvoiceNumber(prefix);
            outStock.setInvoiceNumber(nextInvoice);
        }

        outStock.setEquipmentImagePath(dto.getEquipmentImagePath());
        outStock.setDate(dto.getDate());

        // Populate parent compatibility fields with the first item
        if (dto.getEquipmentDetails() != null && !dto.getEquipmentDetails().isEmpty()) {
            EquipmentDetailDto first = dto.getEquipmentDetails().get(0);
            outStock.setEquipmentName(first.getEquipmentName());
            List<String> firstSns = first.getSerialNumbers();
            if (firstSns != null && !firstSns.isEmpty()) {
                outStock.setSerialNumber(firstSns.get(0));
            } else {
                outStock.setSerialNumber(first.getSerialNumber());
            }
            outStock.setModel(first.getModel());
            outStock.setCount(dto.getEquipmentDetails().stream().mapToInt(EquipmentDetailDto::getQuantity).sum());
        }

        // Map equipment details & Deduct stock
        List<EquipmentDetail> details = new ArrayList<>();
        if (dto.getEquipmentDetails() != null) {
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("DISPATCH");
                
                List<String> sns = detailDto.getSerialNumbers();
                if ((sns == null || sns.isEmpty()) && detailDto.getSerialNumber() != null && !detailDto.getSerialNumber().trim().isEmpty()) {
                    sns = List.of(detailDto.getSerialNumber().trim());
                }

                if (sns != null && !sns.isEmpty()) {
                    detail.setSerialNumber(sns.get(0));
                    List<EquipmentSerialNumber> serialNoEntities = new ArrayList<>();
                    for (String sn : sns) {
                        EquipmentSerialNumber esn = new EquipmentSerialNumber();
                        esn.setEquipmentDetail(detail);
                        esn.setSerialNumber(sn.trim());
                        serialNoEntities.add(esn);
                        
                        // Deduct stock for each individual serial number
                        stockService.deductStock(sn.trim(), 1);
                    }
                    detail.setSerialNumbers(serialNoEntities);
                } else if (detailDto.getSerialNumber() != null) {
                    detail.setSerialNumber(detailDto.getSerialNumber());
                    stockService.deductStock(detailDto.getSerialNumber(), detailDto.getQuantity());
                }

                detail.setEquipmentName(detailDto.getEquipmentName());
                detail.setModel(detailDto.getModel());
                detail.setQuantity(detailDto.getQuantity());
                detail.setType(detailDto.getType());
                detail.setOtherTypeComment(detailDto.getOtherTypeComment());
                details.add(detail);
            }
        }
        outStock.setEquipmentDetails(details);

        OutStock saved = outStockRepository.save(outStock);
        auditLogService.log("CREATE_OUT_STOCK", "Created out-stock transaction. Id: " + saved.getId() + ", Items count: " + saved.getEquipmentDetails().size());
        return saved;
    }

    @Transactional
    public OutStock updateOutStock(Long id, OutStockDto dto) {
        OutStock outStock = getOutStockById(id);
        checkWritePermission(outStock.getCreatedBy());

        // 1. Revert stock of existing details
        for (EquipmentDetail detail : outStock.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.adjustStockOnOutStockDelete(esn.getSerialNumber(), 1);
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.adjustStockOnOutStockDelete(detail.getSerialNumber(), detail.getQuantity());
            }
        }

        // 2. Validate and deduct stock for all new items in DTO
        if (dto.getEquipmentDetails() != null) {
            List<String> seenSerials = new ArrayList<>();
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                List<String> sns = detailDto.getSerialNumbers();
                if ((sns == null || sns.isEmpty()) && detailDto.getSerialNumber() != null && !detailDto.getSerialNumber().trim().isEmpty()) {
                    sns = List.of(detailDto.getSerialNumber().trim());
                }

                if (sns == null || sns.isEmpty()) {
                    throw new BadRequestException("At least one serial number is required.");
                }

                if (detailDto.getQuantity() == null || !detailDto.getQuantity().equals(sns.size())) {
                    throw new BadRequestException("Quantity (" + detailDto.getQuantity() + ") must match the number of serial numbers (" + sns.size() + ") for equipment: " + detailDto.getEquipmentName());
                }

                for (String sn : sns) {
                    if (sn == null || sn.trim().isEmpty()) {
                        throw new BadRequestException("Serial number is required.");
                    }
                    String trimmedSn = sn.trim();
                    String snLower = trimmedSn.toLowerCase();
                    if (seenSerials.contains(snLower)) {
                        throw new BadRequestException("Duplicate Serial Number: '" + trimmedSn + "' entered in multiple rows.");
                    }
                    seenSerials.add(snLower);

                    com.stockmanagement.entity.Stock stock = stockService.findBySerialNumber(trimmedSn)
                            .orElseThrow(() -> new BadRequestException("Serial Number '" + trimmedSn + "' does not exist in stock."));

                    if (!stock.getEquipmentName().equalsIgnoreCase(detailDto.getEquipmentName()) ||
                        (stock.getModel() != null && detailDto.getModel() != null && !stock.getModel().equalsIgnoreCase(detailDto.getModel()))) {
                        throw new BadRequestException("Serial Number '" + trimmedSn + "' does not match the selected Equipment Name and Model.");
                    }

                    if ("Other".equalsIgnoreCase(detailDto.getType()) && (detailDto.getOtherTypeComment() == null || detailDto.getOtherTypeComment().trim().isEmpty())) {
                        throw new BadRequestException("Comments are required when Type is Other.");
                    }

                    if (stock.getQuantity() < 1) {
                        throw new BadRequestException("Serial Number '" + trimmedSn + "' is out of stock.");
                    }
                }
            }
        }

        // 3. Update fields
        outStock.setFromLocation(dto.getFromLocation());
        outStock.setToLocation(dto.getToLocation());
        outStock.setReceiverName(dto.getReceiverName());
        outStock.setDeliveryType(dto.getDeliveryType());
        outStock.setComments(dto.getComments());
        if ("Transport".equalsIgnoreCase(dto.getDeliveryType())) {
            if (dto.getVehicleNumber() == null || dto.getVehicleNumber().trim().isEmpty()) {
                throw new BadRequestException("Vehicle Number is required when Delivery Type is Transport.");
            }
            if (dto.getDriverName() == null || dto.getDriverName().trim().isEmpty()) {
                throw new BadRequestException("Driver Name is required when Delivery Type is Transport.");
            }
            outStock.setVehicleNumber(dto.getVehicleNumber());
            outStock.setDriverName(dto.getDriverName());
            outStock.setDriverNumber(dto.getDriverNumber());
        } else {
            outStock.setVehicleNumber(null);
            outStock.setDriverName(null);
            outStock.setDriverNumber(null);
        }
        outStock.setPurpose(dto.getPurpose());
        outStock.setDispatchedBy(dto.getDispatchedBy());
        outStock.setDestination(dto.getDestination());
        outStock.setRemarks(dto.getRemarks());
        outStock.setDestinationLocation(dto.getDestinationLocation());
        outStock.setTransportMode(dto.getTransportMode());
        outStock.setDate(dto.getDate());
        outStock.setEquipmentImagePath(dto.getEquipmentImagePath());
        outStock.setUpdatedBy(getCurrentUsername());

        if (dto.getEquipmentDetails() != null && !dto.getEquipmentDetails().isEmpty()) {
            EquipmentDetailDto first = dto.getEquipmentDetails().get(0);
            outStock.setEquipmentName(first.getEquipmentName());
            List<String> firstSns = first.getSerialNumbers();
            if (firstSns != null && !firstSns.isEmpty()) {
                outStock.setSerialNumber(firstSns.get(0));
            } else {
                outStock.setSerialNumber(first.getSerialNumber());
            }
            outStock.setModel(first.getModel());
            outStock.setCount(dto.getEquipmentDetails().stream().mapToInt(EquipmentDetailDto::getQuantity).sum());
        } else {
            outStock.setEquipmentName(null);
            outStock.setSerialNumber(null);
            outStock.setModel(null);
            outStock.setCount(0);
        }

        // 4. Update the equipment details & Deduct stock
        outStock.getEquipmentDetails().clear();
        List<EquipmentDetail> newDetails = new ArrayList<>();
        if (dto.getEquipmentDetails() != null) {
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("DISPATCH");
                
                List<String> sns = detailDto.getSerialNumbers();
                if ((sns == null || sns.isEmpty()) && detailDto.getSerialNumber() != null && !detailDto.getSerialNumber().trim().isEmpty()) {
                    sns = List.of(detailDto.getSerialNumber().trim());
                }

                if (sns != null && !sns.isEmpty()) {
                    detail.setSerialNumber(sns.get(0));
                    List<EquipmentSerialNumber> serialNoEntities = new ArrayList<>();
                    for (String sn : sns) {
                        EquipmentSerialNumber esn = new EquipmentSerialNumber();
                        esn.setEquipmentDetail(detail);
                        esn.setSerialNumber(sn.trim());
                        serialNoEntities.add(esn);
                        
                        // Deduct stock for each individual serial number
                        stockService.deductStock(sn.trim(), 1);
                    }
                    detail.setSerialNumbers(serialNoEntities);
                } else if (detailDto.getSerialNumber() != null) {
                    detail.setSerialNumber(detailDto.getSerialNumber());
                    stockService.deductStock(detailDto.getSerialNumber(), detailDto.getQuantity());
                }

                detail.setEquipmentName(detailDto.getEquipmentName());
                detail.setModel(detailDto.getModel());
                detail.setQuantity(detailDto.getQuantity());
                detail.setType(detailDto.getType());
                detail.setOtherTypeComment(detailDto.getOtherTypeComment());
                newDetails.add(detail);
            }
        }
        outStock.getEquipmentDetails().addAll(newDetails);

        OutStock saved = outStockRepository.save(outStock);
        auditLogService.log("UPDATE_OUT_STOCK", "Updated out-stock transaction. Id: " + saved.getId() + ", Items count: " + saved.getEquipmentDetails().size());
        return saved;
    }

    @Transactional
    public void deleteOutStock(Long id) {
        OutStock outStock = getOutStockById(id);
        checkWritePermission(outStock.getCreatedBy());

        // 1. Revert stock
        for (EquipmentDetail detail : outStock.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.adjustStockOnOutStockDelete(esn.getSerialNumber(), 1);
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.adjustStockOnOutStockDelete(detail.getSerialNumber(), detail.getQuantity());
            }
        }

        // 2. Perform soft delete
        outStock.setDeletedAt(java.time.LocalDateTime.now());
        outStock.setDeletedBy(getCurrentUsername());

        outStockRepository.save(outStock);

        auditLogService.log("DELETE_OUT_STOCK", "Soft deleted Out-Stock record. Id: " + id + ", Invoice: " + outStock.getInvoiceNumber());
    }

}
