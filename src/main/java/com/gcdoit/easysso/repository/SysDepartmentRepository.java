package com.gcdoit.easysso.repository;

import com.gcdoit.easysso.entity.SysDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 部门仓储接口
 *
 * @author EasySSO
 */
@Repository
public interface SysDepartmentRepository extends JpaRepository<SysDepartment, Long> {
}
