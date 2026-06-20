package com.flabs.admin_service.access.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.admin_service.access.domain.Department;
import com.flabs.admin_service.access.persistence.entity.DepartmentEntity;

@Component
public class DepartmentEntityMapper {

    public Department toDomain(DepartmentEntity entity) {
        Department department = new Department();
        department.setId(entity.getId());
        department.setCode(entity.getCode());
        department.setName(entity.getName());
        department.setDescription(entity.getDescription());
        department.setCreatedAt(entity.getCreatedAt());
        department.setUpdatedAt(entity.getUpdatedAt());
        return department;
    }

    public DepartmentEntity toEntity(Department department) {
        DepartmentEntity entity = new DepartmentEntity();
        updateEntity(entity, department);
        return entity;
    }

    public void updateEntity(DepartmentEntity entity, Department department) {
        entity.setCode(department.getCode());
        entity.setName(department.getName());
        entity.setDescription(department.getDescription());
    }
}
