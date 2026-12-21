package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "code_functions", indexes = {
        @Index(name = "idx_code_function_project_id", columnList = "project_id"),
        @Index(name = "idx_code_function_name", columnList = "name"),
        @Index(name = "idx_code_function_class_name", columnList = "className"),
        @Index(name = "idx_code_function_file_path", columnList = "filePath"),
        @Index(name = "idx_code_function_language", columnList = "language")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodeFunction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnore
    private CodeProject project;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 500)
    private String signature;

    @Column(length = 255)
    private String className;

    @Column(length = 255)
    private String packageName;

    @Column(nullable = false, length = 500)
    private String filePath;

    @Column(nullable = false, length = 40)
    private String language;

    @Column(nullable = false)
    private Integer lineNumber;

    private Integer endLineNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ComponentType componentType = ComponentType.OTHER;

    @Builder.Default
    private Integer incomingCount = 0;

    @Builder.Default
    private Integer outgoingCount = 0;

    @Column(columnDefinition = "TEXT")
    private String sourceSnippet;

    @Column(columnDefinition = "TEXT")
    private String cachedExplanation;

    private LocalDateTime explanationUpdatedAt;
}
