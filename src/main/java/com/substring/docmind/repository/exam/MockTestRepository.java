package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.MockTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MockTestRepository extends JpaRepository<MockTest, Long> {
    Page<MockTest> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    Optional<MockTest> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
