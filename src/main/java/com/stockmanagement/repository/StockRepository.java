package com.stockmanagement.repository;

import com.stockmanagement.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findBySerialNumber(String serialNumber);

    @Query("SELECT COALESCE(SUM(s.quantity), 0) FROM Stock s")
    Integer sumAvailableStock();
}
