package com.gcdoit.easysso.service;

import com.gcdoit.easysso.entity.SysDepartment;
import com.gcdoit.easysso.repository.SysDepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 部门服务
 *
 * @author EasySSO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final SysDepartmentRepository departmentRepository;

    /**
     * 查询所有部门
     *
     * @return 部门列表
     */
    @Transactional(readOnly = true)
    public List<SysDepartment> listAllDepartments() {
        return departmentRepository.findAll();
    }
}
