package com.substring.docmind.exam;

import com.substring.docmind.entity.Role;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.exam.Quiz;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.exam.QuizAttemptRepository;
import com.substring.docmind.repository.exam.QuizRepository;
import com.substring.docmind.service.exam.ExamAiService;
import com.substring.docmind.service.exam.QuizService;
import com.substring.docmind.service.exam.UserActivityService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamPrepSecurityTest {

    @Mock
    private QuizRepository quizRepository;
    @Mock
    private QuizAttemptRepository attemptRepository;
    @Mock
    private ExamAiService examAiService;
    @Mock
    private UserActivityService userActivityService;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private QuizService quizService;

    @Test
    void studentCannotAccessAnotherStudentsQuiz() {
        User studentA = User.builder().id(1L).username("studentA").role(Role.USER).build();
        User studentB = User.builder().id(2L).username("studentB").role(Role.USER).build();

        when(quizRepository.findByIdAndUser(99L, studentA)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> quizService.getQuiz(99L, studentA));
    }
}
