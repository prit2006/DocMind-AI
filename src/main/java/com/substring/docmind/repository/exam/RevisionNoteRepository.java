package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.RevisionNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RevisionNoteRepository extends JpaRepository<RevisionNote, Long> {
    Page<RevisionNote> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<RevisionNote> findByUserAndNoteTypeOrderByCreatedAtDesc(User user, String noteType);
    Optional<RevisionNote> findByIdAndUser(Long id, User user);
    long countByUser(User user);
}
