package com.stockmanagement.service;

import com.stockmanagement.dto.RoleDto;
import com.stockmanagement.entity.Role;
import com.stockmanagement.exception.BadRequestException;
import com.stockmanagement.exception.ResourceNotFoundException;
import com.stockmanagement.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class RoleService {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AuditLogService auditLogService;

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Role getRoleById(@org.springframework.lang.NonNull Integer id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with id: " + id));
    }

    @Transactional
    public Role createRole(RoleDto dto) {
        if (roleRepository.findByName(dto.getName()).isPresent()) {
            throw new BadRequestException("Role name already exists");
        }
        Role role = new Role();
        // Force uppercase for role naming convention
        String roleName = dto.getName().toUpperCase();
        if (!roleName.startsWith("ROLE_")) {
            roleName = "ROLE_" + roleName;
        }
        role.setName(roleName);
        role.setDescription(dto.getDescription());

        Role saved = roleRepository.save(role);
        auditLogService.log("CREATE_ROLE", "Created role: " + saved.getName());
        return saved;
    }

    @Transactional
    public Role updateRole(@org.springframework.lang.NonNull Integer id, RoleDto dto) {
        Role role = getRoleById(id);

        String targetName = dto.getName().toUpperCase();
        if (!targetName.startsWith("ROLE_")) {
            targetName = "ROLE_" + targetName;
        }

        if ((role.getName().equals("ROLE_ADMIN") || role.getName().equals("ROLE_VIEWER")) 
                && !role.getName().equals(targetName)) {
            throw new BadRequestException("Default role names (ROLE_ADMIN, ROLE_VIEWER) cannot be modified");
        }

        java.util.Optional<Role> existingRole = roleRepository.findByName(targetName);
        if (existingRole.isPresent() && !existingRole.get().getId().equals(id)) {
            throw new BadRequestException("Role name already exists");
        }

        role.setName(targetName);
        role.setDescription(dto.getDescription());

        Role updated = roleRepository.save(role);
        auditLogService.log("UPDATE_ROLE", "Updated role: " + updated.getName());
        return updated;
    }

    @Transactional
    public void deleteRole(@org.springframework.lang.NonNull Integer id) {
        Role role = getRoleById(id);
        if (role.getName().equals("ROLE_ADMIN") || role.getName().equals("ROLE_VIEWER")) {
            throw new BadRequestException("Default roles (ROLE_ADMIN, ROLE_VIEWER) cannot be deleted");
        }
        roleRepository.delete(role);
        auditLogService.log("DELETE_ROLE", "Deleted role: " + role.getName());
    }
}
