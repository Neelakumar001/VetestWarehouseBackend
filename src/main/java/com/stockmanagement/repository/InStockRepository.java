package com.stockmanagement.repository;

import com.stockmanagement.entity.InStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InStockRepository extends JpaRepository<InStock, Long> {
    
    @Query("SELECT DISTINCT i FROM InStock i LEFT JOIN i.equipmentDetails d WHERE " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "i.receiverName LIKE %:search% OR " +
           "i.invoiceNumber LIKE %:search% OR " +
           "i.deliveryType LIKE %:search% OR " +
           "i.equipmentFrom LIKE %:search% OR " +
           "i.fromLocation LIKE %:search% OR " +
           "i.supplierName LIKE %:search% OR " +
           "i.remarks LIKE %:search%")
    Page<InStock> searchInStocks(@Param("search") String search, Pageable pageable);

    @Query("SELECT COALESCE(SUM(d.quantity), 0) FROM InStock i JOIN i.equipmentDetails d")
    Integer sumTotalInStock();

    @Query("SELECT MAX(i.invoiceNumber) FROM InStock i WHERE i.invoiceNumber LIKE :prefix%")
    String findMaxInvoiceNumberWithPrefix(@Param("prefix") String prefix);

    long countByDate(java.time.LocalDate date);

    @Query("SELECT DISTINCT i FROM InStock i LEFT JOIN i.equipmentDetails d WHERE " +
           "(:search IS NULL OR :search = '' OR " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "i.receiverName LIKE %:search% OR " +
           "i.invoiceNumber LIKE %:search% OR " +
           "i.deliveryType LIKE %:search% OR " +
           "i.equipmentFrom LIKE %:search% OR " +
           "i.fromLocation LIKE %:search% OR " +
           "i.supplierName LIKE %:search% OR " +
           "i.remarks LIKE %:search%) AND " +
           "(:startDate IS NULL OR i.date >= :startDate) AND " +
           "(:endDate IS NULL OR i.date <= :endDate)")
    Page<InStock> findFilteredInStocksPage(
            @Param("search") String search,
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            Pageable pageable);

    @Query("SELECT DISTINCT i FROM InStock i LEFT JOIN i.equipmentDetails d WHERE " +
           "(:search IS NULL OR :search = '' OR " +
           "d.serialNumber LIKE %:search% OR " +
           "d.equipmentName LIKE %:search% OR " +
           "i.receiverName LIKE %:search% OR " +
           "i.invoiceNumber LIKE %:search% OR " +
           "i.deliveryType LIKE %:search% OR " +
           "i.equipmentFrom LIKE %:search% OR " +
           "i.fromLocation LIKE %:search% OR " +
           "i.supplierName LIKE %:search% OR " +
           "i.remarks LIKE %:search%) AND " +
           "(:startDate IS NULL OR i.date >= :startDate) AND " +
           "(:endDate IS NULL OR i.date <= :endDate)")
    java.util.List<InStock> findFilteredInStocks(
            @Param("search") String search,
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            org.springframework.data.domain.Sort sort);

    @Query("SELECT COUNT(i) FROM InStock i WHERE (:startDate IS NULL OR i.date >= :startDate) AND (:endDate IS NULL OR i.date <= :endDate)")
    long countByDateRange(@Param("startDate") java.time.LocalDate startDate, @Param("endDate") java.time.LocalDate endDate);
}
