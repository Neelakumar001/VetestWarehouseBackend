package com.stockmanagement.repository;

import com.stockmanagement.entity.OutStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OutStockRepository extends JpaRepository<OutStock, Long> {
    
    @Query("SELECT DISTINCT o FROM OutStock o LEFT JOIN o.equipmentDetails d WHERE " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "o.receiverName LIKE %:search% OR " +
           "o.deliveryType LIKE %:search% OR " +
           "o.comments LIKE %:search% OR " +
           "o.fromLocation LIKE %:search% OR " +
           "o.toLocation LIKE %:search% OR " +
           "o.invoiceNumber LIKE %:search% OR " +
           "o.purpose LIKE %:search% OR " +
           "o.dispatchedBy LIKE %:search% OR " +
           "o.destination LIKE %:search% OR " +
           "o.remarks LIKE %:search% OR " +
           "o.destinationLocation LIKE %:search% OR " +
           "o.createdBy LIKE %:search%")
    Page<OutStock> searchOutStocks(@Param("search") String search, Pageable pageable);

    @Query("SELECT COALESCE(SUM(d.quantity), 0) FROM EquipmentDetail d WHERE d.parentType = 'DISPATCH'")
    Integer sumTotalOutStock();

    @Query("SELECT MAX(o.invoiceNumber) FROM OutStock o WHERE o.invoiceNumber LIKE :prefix%")
    String findMaxInvoiceNumberWithPrefix(@Param("prefix") String prefix);

    @Query("SELECT DISTINCT o FROM OutStock o LEFT JOIN o.equipmentDetails d WHERE " +
           "(:search IS NULL OR :search = '' OR " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "o.receiverName LIKE %:search% OR " +
           "o.deliveryType LIKE %:search% OR " +
           "o.comments LIKE %:search% OR " +
           "o.fromLocation LIKE %:search% OR " +
           "o.toLocation LIKE %:search% OR " +
           "o.invoiceNumber LIKE %:search% OR " +
           "o.purpose LIKE %:search% OR " +
           "o.dispatchedBy LIKE %:search% OR " +
           "o.destination LIKE %:search% OR " +
           "o.remarks LIKE %:search% OR " +
           "o.destinationLocation LIKE %:search% OR " +
           "o.createdBy LIKE %:search%) AND " +
           "(:startDate IS NULL OR o.date >= :startDate) AND " +
           "(:endDate IS NULL OR o.date <= :endDate)")
    Page<OutStock> findFilteredOutStocksPage(
            @Param("search") String search,
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            Pageable pageable);

    @Query("SELECT DISTINCT o FROM OutStock o LEFT JOIN o.equipmentDetails d WHERE " +
           "(:search IS NULL OR :search = '' OR " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "o.receiverName LIKE %:search% OR " +
           "o.deliveryType LIKE %:search% OR " +
           "o.comments LIKE %:search% OR " +
           "o.fromLocation LIKE %:search% OR " +
           "o.toLocation LIKE %:search% OR " +
           "o.invoiceNumber LIKE %:search% OR " +
           "o.purpose LIKE %:search% OR " +
           "o.dispatchedBy LIKE %:search% OR " +
           "o.destination LIKE %:search% OR " +
           "o.remarks LIKE %:search% OR " +
           "o.destinationLocation LIKE %:search% OR " +
           "o.createdBy LIKE %:search%) AND " +
           "(:startDate IS NULL OR o.date >= :startDate) AND " +
           "(:endDate IS NULL OR o.date <= :endDate)")
    java.util.List<OutStock> findFilteredOutStocks(
            @Param("search") String search,
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            org.springframework.data.domain.Sort sort);

    @Query("SELECT COUNT(o) FROM OutStock o WHERE (:startDate IS NULL OR o.date >= :startDate) AND (:endDate IS NULL OR o.date <= :endDate)")
    long countByDateRange(@Param("startDate") java.time.LocalDate startDate, @Param("endDate") java.time.LocalDate endDate);

    long countByDate(java.time.LocalDate date);
}
