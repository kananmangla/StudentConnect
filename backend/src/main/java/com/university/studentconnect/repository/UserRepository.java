package com.university.studentconnect.repository;

import com.university.studentconnect.model.User;
import com.university.studentconnect.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRole(Role role);
    List<User> findByDepartmentIdAndRole(Long departmentId, Role role);
}
