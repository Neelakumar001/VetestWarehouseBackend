package com.stockmanagement.service;

import com.stockmanagement.entity.Stock;
import com.stockmanagement.exception.BadRequestException;
import com.stockmanagement.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class StockService {

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private AuditLogService auditLogService;

    public Optional<Stock> findBySerialNumber(String serialNumber) {
        return stockRepository.findBySerialNumber(serialNumber);
    }

    public Integer getAvailableStockCount() {
        return stockRepository.sumAvailableStock();
    }

    public java.util.List<Stock> getAllStock() {
        return stockRepository.findAll();
    }

    @Transactional
    public Stock getOrCreateStock(String serialNumber, String equipmentName, String model) {
        return stockRepository.findBySerialNumber(serialNumber)
                .orElseGet(() -> {
                    Stock newStock = new Stock();
                    newStock.setSerialNumber(serialNumber);
                    newStock.setEquipmentName(equipmentName != null ? equipmentName : "Unknown Equipment");
                    newStock.setModel(model != null ? model : "N/A");
                    newStock.setQuantity(0);
                    return stockRepository.save(newStock);
                });
    }

    @Transactional
    public void addStock(String serialNumber, String equipmentName, String model, Integer count) {
        Stock stock = getOrCreateStock(serialNumber, equipmentName, model);
        stock.setQuantity(stock.getQuantity() + count);
        // Sync equipment name and model if they were unknown but are now provided
        if (equipmentName != null && !"Unknown Equipment".equals(equipmentName)) {
            stock.setEquipmentName(equipmentName);
        }
        if (model != null && !"N/A".equals(model)) {
            stock.setModel(model);
        }
        stockRepository.save(stock);
        auditLogService.log("STOCK_ADD", "Added " + count + " units of serial " + serialNumber + ". New balance: " + stock.getQuantity());
    }

    @Transactional
    public void deductStock(String serialNumber, Integer count) {
        Stock stock = stockRepository.findBySerialNumber(serialNumber)
                .orElseThrow(() -> new BadRequestException("Selected equipment is out of stock."));
        
        if (stock.getQuantity() == 0) {
            throw new BadRequestException("Selected equipment is out of stock.");
        }
        
        if (stock.getQuantity() < count) {
            throw new BadRequestException("Dispatch quantity cannot exceed available stock.");
        }
        
        stock.setQuantity(stock.getQuantity() - count);
        stockRepository.save(stock);
        auditLogService.log("STOCK_DEDUCT", "Deducted " + count + " units of serial " + serialNumber + ". New balance: " + stock.getQuantity());
    }

    @Transactional
    public void adjustStockOnInStockUpdate(String oldSerial, Integer oldCount, String newSerial, Integer newCount, String equipmentName, String model) {
        // First reverse the old In-Stock add (deduct from old stock)
        if (oldSerial.equals(newSerial)) {
            Stock stock = stockRepository.findBySerialNumber(oldSerial)
                    .orElseThrow(() -> new BadRequestException("Stock not found for serial " + oldSerial));
            int netChange = newCount - oldCount;
            if (stock.getQuantity() + netChange < 0) {
                throw new BadRequestException("Cannot update In-Stock count. Resulting stock quantity for serial " + oldSerial + " would be negative (" + (stock.getQuantity() + netChange) + ").");
            }
            stock.setQuantity(stock.getQuantity() + netChange);
            if (equipmentName != null) stock.setEquipmentName(equipmentName);
            if (model != null) stock.setModel(model);
            stockRepository.save(stock);
        } else {
            // Deduct old count from old serial
            Stock oldStock = stockRepository.findBySerialNumber(oldSerial)
                    .orElseThrow(() -> new BadRequestException("Stock not found for old serial " + oldSerial));
            if (oldStock.getQuantity() - oldCount < 0) {
                throw new BadRequestException("Cannot update In-Stock serial. Reverting old transaction would make stock for " + oldSerial + " negative.");
            }
            oldStock.setQuantity(oldStock.getQuantity() - oldCount);
            stockRepository.save(oldStock);

            // Add new count to new serial
            addStock(newSerial, equipmentName, model, newCount);
        }
    }

    @Transactional
    public void adjustStockOnInStockDelete(String serialNumber, Integer count) {
        Stock stock = stockRepository.findBySerialNumber(serialNumber)
                .orElseThrow(() -> new BadRequestException("Stock not found for serial " + serialNumber));
        if (stock.getQuantity() - count < 0) {
            throw new BadRequestException("Cannot delete In-Stock record. Deleting would make stock for " + serialNumber + " negative.");
        }
        stock.setQuantity(stock.getQuantity() - count);
        stockRepository.save(stock);
    }

    @Transactional
    public void adjustStockOnOutStockUpdate(String oldSerial, Integer oldCount, String newSerial, Integer newCount, String equipmentName, String model) {
        // Reverse old Out-Stock deduction (add old count back)
        if (oldSerial.equals(newSerial)) {
            Stock stock = stockRepository.findBySerialNumber(oldSerial)
                    .orElseThrow(() -> new BadRequestException("Stock not found for serial " + oldSerial));
            int netChange = oldCount - newCount; // e.g. was 5, now 8: netChange = -3. If was 5, now 3: netChange = +2
            if (stock.getQuantity() + netChange < 0) {
                throw new BadRequestException("Cannot update Out-Stock count. Insufficient stock for serial " + oldSerial + ". Current available: " + stock.getQuantity() + ", Required additional: " + (-netChange));
            }
            stock.setQuantity(stock.getQuantity() + netChange);
            if (equipmentName != null) stock.setEquipmentName(equipmentName);
            if (model != null) stock.setModel(model);
            stockRepository.save(stock);
        } else {
            // Add back oldCount to oldSerial
            Stock oldStock = stockRepository.findBySerialNumber(oldSerial)
                    .orElseThrow(() -> new BadRequestException("Stock not found for old serial " + oldSerial));
            oldStock.setQuantity(oldStock.getQuantity() + oldCount);
            stockRepository.save(oldStock);

            // Deduct newCount from newSerial
            deductStock(newSerial, newCount);
        }
    }

    @Transactional
    public void adjustStockOnOutStockDelete(String serialNumber, Integer count) {
        Stock stock = stockRepository.findBySerialNumber(serialNumber)
                .orElseThrow(() -> new BadRequestException("Stock not found for serial " + serialNumber));
        stock.setQuantity(stock.getQuantity() + count);
        stockRepository.save(stock);
    }
}
