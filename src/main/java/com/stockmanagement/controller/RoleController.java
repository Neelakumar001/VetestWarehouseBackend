package com.stockmanagement.controller;

import com.stockmanagement.dto.RoleDto;
import com.stockmanagement.entity.Role;
import com.stockmanagement.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    public ResponseEntity<List<RoleDto>> getAllRoles() {
        List<Role> roles = roleService.getAllRoles();
        List<RoleDto> dtos = roles.stream().map(this::convertToDto).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleDto> getRoleById(@PathVariable @org.springframework.lang.NonNull Integer id) {
        Role role = roleService.getRoleById(id);
        return ResponseEntity.ok(convertToDto(role));
    }

    @PostMapping
    public ResponseEntity<RoleDto> createRole(@Valid @RequestBody RoleDto roleDto) {
        Role created = roleService.createRole(roleDto);
        return ResponseEntity.ok(convertToDto(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoleDto> updateRole(@PathVariable @org.springframework.lang.NonNull Integer id, @Valid @RequestBody RoleDto roleDto) {
        Role updated = roleService.updateRole(id, roleDto);
        return ResponseEntity.ok(convertToDto(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRole(@PathVariable @org.springframework.lang.NonNull Integer id) {
        roleService.deleteRole(id);
        return ResponseEntity.ok().body(Map.of("message", "Role deleted successfully"));
    }

    private RoleDto convertToDto(Role role) {
        RoleDto dto = new RoleDto();
        dto.setId(role.getId());
        dto.setName(role.getName());
        dto.setDescription(role.getDescription());
        return dto;
    }
}
