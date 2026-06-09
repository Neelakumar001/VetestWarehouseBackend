package com.stockmanagement.config;

import com.stockmanagement.entity.Role;
import com.stockmanagement.entity.User;
import com.stockmanagement.entity.EquipmentDetail;
import com.stockmanagement.entity.InStock;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.repository.RoleRepository;
import com.stockmanagement.repository.UserRepository;
import com.stockmanagement.repository.InStockRepository;
import com.stockmanagement.repository.OutStockRepository;
import com.stockmanagement.repository.StockRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.Collections;

@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private InStockRepository inStockRepository;

    @Autowired
    private OutStockRepository outStockRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        // 0. Self-healing: Drop invalid polymorphic foreign key constraint if it exists
        try {
            jdbcTemplate.execute("ALTER TABLE equipment_details DROP FOREIGN KEY FK4cwtycthgixmgioumgqlbskjf");
            System.out.println("DataSeeder: Successfully dropped invalid foreign key constraint FK4cwtycthgixmgioumgqlbskjf");
        } catch (Exception e) {
            // Ignore if the constraint was already dropped or doesn't exist
            System.out.println("DataSeeder: Invalid foreign key constraint FK4cwtycthgixmgioumgqlbskjf not found or already dropped.");
        }

        // Self-healing: Drop product_image_path column from in_stock if it exists
        try {
            jdbcTemplate.execute("ALTER TABLE in_stock DROP COLUMN product_image_path");
            System.out.println("DataSeeder: Successfully dropped column product_image_path from in_stock");
        } catch (Exception e) {
            // Ignore if the column was already dropped or doesn't exist
            System.out.println("DataSeeder: Column product_image_path in in_stock table not found or already dropped.");
        }

        // Self-healing: Add invoice_number column to out_stock if it doesn't exist
        try {
            jdbcTemplate.execute("ALTER TABLE out_stock ADD COLUMN invoice_number VARCHAR(100)");
            System.out.println("DataSeeder: Successfully added invoice_number column to out_stock");
        } catch (Exception e) {
            System.out.println("DataSeeder: Column invoice_number in out_stock table already exists or could not be added.");
        }

        // Self-healing: Add delivery_type column to out_stock if it doesn't exist
        try {
            jdbcTemplate.execute("ALTER TABLE out_stock ADD COLUMN delivery_type VARCHAR(50)");
            System.out.println("DataSeeder: Successfully added delivery_type column to out_stock");
        } catch (Exception e) {
            System.out.println("DataSeeder: Column delivery_type in out_stock table already exists or could not be added.");
        }

        // Self-healing: Add comments column to out_stock if it doesn't exist
        try {
            jdbcTemplate.execute("ALTER TABLE out_stock ADD COLUMN comments VARCHAR(1000)");
            System.out.println("DataSeeder: Successfully added comments column to out_stock");
        } catch (Exception e) {
            System.out.println("DataSeeder: Column comments in out_stock table already exists or could not be added.");
        }

        // Self-healing: Add type column to equipment_details if it doesn't exist
        try {
            jdbcTemplate.execute("ALTER TABLE equipment_details ADD COLUMN type VARCHAR(50)");
            System.out.println("DataSeeder: Successfully added type column to equipment_details");
        } catch (Exception e) {
            System.out.println("DataSeeder: Column type in equipment_details table already exists or could not be added.");
        }

        // Self-healing: Add other_type_comment column to equipment_details if it doesn't exist
        try {
            jdbcTemplate.execute("ALTER TABLE equipment_details ADD COLUMN other_type_comment VARCHAR(255)");
            System.out.println("DataSeeder: Successfully added other_type_comment column to equipment_details");
        } catch (Exception e) {
            System.out.println("DataSeeder: Column other_type_comment in equipment_details table already exists or could not be added.");
        }

        // Self-healing: Add settings table if it doesn't exist
        try {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS settings (key_name VARCHAR(100) PRIMARY KEY, key_value TEXT)");
            System.out.println("DataSeeder: Successfully created settings table");
        } catch (Exception e) {
            System.out.println("DataSeeder: Settings table creation failed: " + e.getMessage());
        }

        // 1. Ensure ROLE_ADMIN role exists
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName("ROLE_ADMIN");
                    role.setDescription("Administrator with full permissions");
                    return roleRepository.save(role);
                });

        // 2. Ensure ROLE_VIEWER role exists
        roleRepository.findByName("ROLE_VIEWER")
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName("ROLE_VIEWER");
                    role.setDescription("Viewer with read-only permissions");
                    return roleRepository.save(role);
                });

        // 3. Ensure default admin user exists in the database and has correct password hash
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setEmail("admin@stockmanagement.com");
            admin.setFullName("System Admin");
            admin.setEnabled(true);
            admin.setRoles(Collections.singleton(adminRole));
            userRepository.save(admin);
        } else {
            // If admin exists, reset password hash to ensure it matches admin123
            userRepository.findByUsername("admin").ifPresent(admin -> {
                admin.setPassword(passwordEncoder.encode("admin123"));
                userRepository.save(admin);
            });
        }

        // 4. Migrate existing InStock records to EquipmentDetail child table
        inStockRepository.findAll().forEach((InStock in) -> {
            if ((in.getEquipmentDetails() == null || in.getEquipmentDetails().isEmpty()) && in.getSerialNumber() != null) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("IN_STOCK");
                detail.setSerialNumber(in.getSerialNumber());
                detail.setQuantity(in.getCount() != null ? in.getCount() : 1);
                
                // Try to resolve equipment name and model from Stock table
                String name = "Unknown Equipment";
                String modelStr = "N/A";
                var stockOpt = stockRepository.findBySerialNumber(in.getSerialNumber());
                if (stockOpt.isPresent()) {
                    name = stockOpt.get().getEquipmentName();
                    modelStr = stockOpt.get().getModel();
                }
                detail.setEquipmentName(name);
                detail.setModel(modelStr);
                
                in.getEquipmentDetails().add(detail);
                inStockRepository.save(in);
            }
        });

        // 5. Migrate existing OutStock records to EquipmentDetail child table
        outStockRepository.findAll().forEach((OutStock out) -> {
            if ((out.getEquipmentDetails() == null || out.getEquipmentDetails().isEmpty()) && out.getSerialNumber() != null) {
                EquipmentDetail detail = new EquipmentDetail();
                detail.setParentType("DISPATCH");
                detail.setSerialNumber(out.getSerialNumber());
                detail.setEquipmentName(out.getEquipmentName() != null ? out.getEquipmentName() : "Unknown Equipment");
                detail.setModel(out.getModel() != null ? out.getModel() : "N/A");
                detail.setQuantity(out.getCount() != null ? out.getCount() : 1);
                
                out.getEquipmentDetails().add(detail);
                outStockRepository.save(out);
            }
        });

        // 6. Migrate legacy serial numbers to new child table
        try {
            jdbcTemplate.execute(
                "INSERT INTO equipment_serial_numbers (equipment_id, serial_number) " +
                "SELECT id, serial_number FROM equipment_details " +
                "WHERE id NOT IN (SELECT DISTINCT equipment_id FROM equipment_serial_numbers) " +
                "AND serial_number IS NOT NULL AND TRIM(serial_number) != ''"
            );
            System.out.println("DataSeeder: Successfully migrated legacy serial numbers to equipment_serial_numbers table");
        } catch (Exception e) {
            System.out.println("DataSeeder: Legacy serial number migration bypassed or failed: " + e.getMessage());
        }
    }
}
