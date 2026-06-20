package com.flabs.admin_service.access.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.access.domain.Department;
import com.flabs.admin_service.access.exceptions.DepartmentConflictException;
import com.flabs.admin_service.access.exceptions.DepartmentNotFoundException;
import com.flabs.admin_service.access.persistence.entity.DepartmentEntity;
import com.flabs.admin_service.access.persistence.mapper.DepartmentEntityMapper;
import com.flabs.admin_service.access.persistence.repository.DepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.UserDepartmentRepository;
import com.flabs.admin_service.access.web.CreateDepartmentRequest;
import com.flabs.admin_service.access.web.UpdateDepartmentRequest;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class DepartmentService {

    private static final Logger log = LoggerFactory.getLogger(DepartmentService.class);

    private final DepartmentRepository departmentRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final DepartmentEntityMapper mapper;
    private final Validator validator;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            UserDepartmentRepository userDepartmentRepository,
            DepartmentEntityMapper mapper,
            Validator validator) {
        this.departmentRepository = departmentRepository;
        this.userDepartmentRepository = userDepartmentRepository;
        this.mapper = mapper;
        this.validator = validator;
    }

    @Transactional
    public Department createDepartment(CreateDepartmentRequest request) {
        Department department = toDomain(request);
        validate(department);
        ensureCodeAvailable(department.getCode());
        DepartmentEntity entity = departmentRepository.save(mapper.toEntity(department));
        log.info("Departamento creado id={} code='{}'", entity.getId(), entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public Department findById(UUID id) {
        return mapper.toDomain(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<Department> findAll() {
        List<Department> result = departmentRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Listando departamentos count={}", result.size());
        return result;
    }

    @Transactional
    public Department updateDepartment(UUID id, UpdateDepartmentRequest request) {
        DepartmentEntity entity = findEntity(id);
        Department updated = toDomain(request);
        validate(updated);
        ensureCodeAvailable(updated.getCode(), id);
        mapper.updateEntity(entity, updated);
        entity = departmentRepository.save(entity);
        log.info("Departamento actualizado id={} code='{}'", id, entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional
    public void deleteDepartment(UUID id) {
        DepartmentEntity entity = findEntity(id);
        log.info("Departamento eliminado id={} code='{}'", id, entity.getCode());
        userDepartmentRepository.deleteAll(userDepartmentRepository.findByIdDepartmentId(id));
        departmentRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public DepartmentEntity findEntity(UUID id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException(id));
    }

    private Department toDomain(CreateDepartmentRequest request) {
        Department department = new Department();
        department.setCode(normalizeCode(request.getCode()));
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        return department;
    }

    private void validate(Department department) {
        var violations = validator.validate(department);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Department validation failed", violations);
        }
    }

    private void ensureCodeAvailable(String code) {
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            log.warn("Conflicto: departamento ya existe code='{}'", code);
            throw new DepartmentConflictException(code);
        }
    }

    private void ensureCodeAvailable(String code, UUID id) {
        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            log.warn("Conflicto: departamento ya existe en otro registro code='{}' id={}", code, id);
            throw new DepartmentConflictException(code);
        }
    }

    private String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
