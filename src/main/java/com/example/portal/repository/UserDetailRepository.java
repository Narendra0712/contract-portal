package com.example.portal.repository;

import com.example.portal.entity.UserDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserDetailRepository extends JpaRepository<UserDetail, Long> {

    Optional<UserDetail> findByLoginIdIgnoreCase(String loginId);

    Optional<UserDetail> findFirstByAccountNoIgnoreCaseAndDateOfBirthIsNotNull(String accountNo);
}
