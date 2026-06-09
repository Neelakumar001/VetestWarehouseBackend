package com.stockmanagement.service;

import com.stockmanagement.dto.InStockDto;
import com.stockmanagement.dto.EquipmentDetailDto;
import com.stockmanagement.entity.InStock;
import com.stockmanagement.entity.EquipmentDetail;
import com.stockmanagement.entity.EquipmentSerialNumber;
import com.stockmanagement.exception.ResourceNotFoundException;
import com.stockmanagement.repository.InStockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class InStockService {

    @Autowired
    private InStockRepository inStockRepository;

    @Autowired
    private StockService stockService;

    @Autowired
    private AuditLogService auditLogService;

    public List<InStock> getAllInStocks() {
        return inStockRepository.findAll();
    }

    public Page<InStock> getInStocks(
            String search,
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            @org.springframework.lang.NonNull Pageable pageable) {
        return inStockRepository.findFilteredInStocksPage(
                search == null || search.trim().isEmpty() ? null : search,
                startDate,
                endDate,
                pageable
        );
    }

    public java.util.List<InStock> getFilteredInStocks(
            String search,
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            org.springframework.data.domain.Sort sort) {
        return inStockRepository.findFilteredInStocks(
                search == null || search.trim().isEmpty() ? null : search,
                startDate,
                endDate,
                sort
        );
    }

    public long getCreatedTodayCount() {
        return inStockRepository.countByDate(java.time.LocalDate.now());
    }

    public long countByDateRange(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        return inStockRepository.countByDateRange(startDate, endDate);
    }

    public InStock getInStockById(@org.springframework.lang.NonNull Long id) {
        return inStockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("In-Stock record not found with id: " + id));
    }

    public Integer getTotalInStockCount() {
        return inStockRepository.sumTotalInStock();
    }

    public String generateNextInvoiceNumber(String prefix) {
        String maxInvoice = inStockRepository.findMaxInvoiceNumberWithPrefix(prefix);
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
    public InStock createInStock(InStockDto dto) {
        InStock inStock = new InStock();
        inStock.setCreatedBy(getCurrentUsername());
        inStock.setUpdatedBy(getCurrentUsername());
        inStock.setDate(dto.getDate());
        
        if (dto.getInvoiceNumber() != null && !dto.getInvoiceNumber().trim().isEmpty()) {
            inStock.setInvoiceNumber(dto.getInvoiceNumber());
        } else {
            String prefix = "VI" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
            String nextInvoice = generateNextInvoiceNumber(prefix);
            inStock.setInvoiceNumber(nextInvoice);
        }

        inStock.setReceiverName(dto.getReceiverName());
        inStock.setCategory(dto.getCategory() != null ? dto.getCategory() : "NEW");
        inStock.setEquipmentFrom(dto.getEquipmentFrom());
        inStock.setFromLocation(dto.getFromLocation());
        inStock.setDeliveryType(dto.getDeliveryType());
        inStock.setSupplierName(dto.getSupplierName());
        inStock.setRemarks(dto.getRemarks());

        // Populate parent compatibility fields with the first item
        if (dto.getEquipmentDetails() != null && !dto.getEquipmentDetails().isEmpty()) {
            EquipmentDetailDto first = dto.getEquipmentDetails().get(0);
            List<String> firstSns = first.getSerialNumbers();
            if (firstSns != null && !firstSns.isEmpty()) {
                inStock.setSerialNumber(firstSns.get(0));
            } else {
                inStock.setSerialNumber(first.getSerialNumber());
            }
            inStock.setCount(dto.getEquipmentDetails().stream().mapToInt(EquipmentDetailDto::getQuantity).sum());
        }

        // Map equipment details
        List<EquipmentDetail> details = new ArrayList<>();
        if (dto.getEquipmentDetails() != null) {
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("IN_STOCK");
                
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
                    }
                    detail.setSerialNumbers(serialNoEntities);
                } else {
                    detail.setSerialNumber(detailDto.getSerialNumber());
                }

                detail.setEquipmentName(detailDto.getEquipmentName());
                detail.setModel(detailDto.getModel());
                detail.setQuantity(detailDto.getQuantity());
                details.add(detail);
            }
        }
        inStock.setEquipmentDetails(details);

        InStock saved = inStockRepository.save(inStock);

        // Add count to Stock for all items
        for (EquipmentDetail detail : saved.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.addStock(
                            esn.getSerialNumber(),
                            detail.getEquipmentName(),
                            detail.getModel(),
                            1
                    );
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.addStock(
                        detail.getSerialNumber(),
                        detail.getEquipmentName(),
                        detail.getModel(),
                        detail.getQuantity()
                );
            }
        }

        auditLogService.log("CREATE_IN_STOCK", "Created in-stock transaction. Id: " + saved.getId() + ", Items count: " + saved.getEquipmentDetails().size());
        return saved;
    }

    @Transactional
    public InStock updateInStock(@org.springframework.lang.NonNull Long id, InStockDto dto) {
        InStock inStock = getInStockById(id);
        checkWritePermission(inStock.getCreatedBy());

        // 1. Revert stock of existing details
        for (EquipmentDetail detail : inStock.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.adjustStockOnInStockDelete(esn.getSerialNumber(), 1);
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.adjustStockOnInStockDelete(detail.getSerialNumber(), detail.getQuantity());
            }
        }

        // 2. Update basic fields
        inStock.setDate(dto.getDate());
        inStock.setReceiverName(dto.getReceiverName());
        inStock.setCategory(dto.getCategory() != null ? dto.getCategory() : "NEW");
        inStock.setEquipmentFrom(dto.getEquipmentFrom());
        inStock.setFromLocation(dto.getFromLocation());
        inStock.setDeliveryType(dto.getDeliveryType());
        inStock.setSupplierName(dto.getSupplierName());
        inStock.setRemarks(dto.getRemarks());
        inStock.setUpdatedBy(getCurrentUsername());

        // 3. Set compatibility fields on parent from first detail item
        if (dto.getEquipmentDetails() != null && !dto.getEquipmentDetails().isEmpty()) {
            EquipmentDetailDto first = dto.getEquipmentDetails().get(0);
            List<String> firstSns = first.getSerialNumbers();
            if (firstSns != null && !firstSns.isEmpty()) {
                inStock.setSerialNumber(firstSns.get(0));
            } else {
                inStock.setSerialNumber(first.getSerialNumber());
            }
            inStock.setCount(dto.getEquipmentDetails().stream().mapToInt(EquipmentDetailDto::getQuantity).sum());
        } else {
            inStock.setSerialNumber(null);
            inStock.setCount(0);
        }

        // 4. Update the equipment details
        inStock.getEquipmentDetails().clear();
        List<EquipmentDetail> newDetails = new ArrayList<>();
        if (dto.getEquipmentDetails() != null) {
            for (EquipmentDetailDto detailDto : dto.getEquipmentDetails()) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("IN_STOCK");
                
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
                    }
                    detail.setSerialNumbers(serialNoEntities);
                } else {
                    detail.setSerialNumber(detailDto.getSerialNumber());
                }

                detail.setEquipmentName(detailDto.getEquipmentName());
                detail.setModel(detailDto.getModel());
                detail.setQuantity(detailDto.getQuantity());
                newDetails.add(detail);
            }
        }
        inStock.getEquipmentDetails().addAll(newDetails);

        // 5. Save inStock
        InStock saved = inStockRepository.save(inStock);

        // 6. Add stock for the updated details
        for (EquipmentDetail detail : saved.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.addStock(
                            esn.getSerialNumber(),
                            detail.getEquipmentName(),
                            detail.getModel(),
                            1
                    );
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.addStock(
                        detail.getSerialNumber(),
                        detail.getEquipmentName(),
                        detail.getModel(),
                        detail.getQuantity()
                );
            }
        }

        auditLogService.log("UPDATE_IN_STOCK", "Updated in-stock transaction. Id: " + saved.getId() + ", Items count: " + saved.getEquipmentDetails().size());
        return saved;
    }

    @Transactional
    public void deleteInStock(@org.springframework.lang.NonNull Long id) {
        InStock inStock = getInStockById(id);
        checkWritePermission(inStock.getCreatedBy());

        // 1. Revert stock (deduct quantities of all equipment details from stock)
        for (EquipmentDetail detail : inStock.getEquipmentDetails()) {
            if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
                for (EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                    stockService.adjustStockOnInStockDelete(esn.getSerialNumber(), 1);
                }
            } else if (detail.getSerialNumber() != null) {
                stockService.adjustStockOnInStockDelete(detail.getSerialNumber(), detail.getQuantity());
            }
        }

        // 2. Perform soft delete
        inStock.setDeletedAt(java.time.LocalDateTime.now());

        // Get current username
        String username = getCurrentUsername();
        inStock.setDeletedBy(username);

        inStockRepository.save(inStock);

        auditLogService.log("DELETE_IN_STOCK", "Soft deleted In-Stock record. Id: " + id + ", Invoice: " + inStock.getInvoiceNumber());
    }

}
