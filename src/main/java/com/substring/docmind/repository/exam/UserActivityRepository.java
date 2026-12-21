package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.UserActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserActivityRepository extends JpaRepository<UserActivity, Long> {
    Page<UserActivity> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<UserActivity> findByUserOrderByCreatedAtDesc(User user);
    Page<UserActivity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<UserActivity> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
    Optional<UserActivity> findByIdAndUser(Long id, User user);
    long countByUser(User user);
    Optional<UserActivity> findFirstByUserOrderByCreatedAtDesc(User user);
    void deleteByUserAndActivityTypeInAndReferenceId(User user, List<String> activityTypes, Long referenceId);
}
