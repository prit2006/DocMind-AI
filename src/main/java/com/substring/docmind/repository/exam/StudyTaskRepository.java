package com.substring.docmind.repository.exam;

import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.StudyTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {
    Optional<StudyTask> findByIdAndStudyPlanUser(Long id, User user);
    long countByStudyPlanUserAndCompletedTrue(User user);
    long countByCompletedTrue();
}
