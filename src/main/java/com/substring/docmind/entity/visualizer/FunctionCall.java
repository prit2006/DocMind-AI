package com.substring.docmind.entity.visualizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "function_calls", indexes = {
        @Index(name = "idx_function_call_project_id", columnList = "project_id"),
        @Index(name = "idx_function_call_caller_id", columnList = "caller_id"),
        @Index(name = "idx_function_call_callee_id", columnList = "callee_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FunctionCall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnore
    private CodeProject project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caller_id", nullable = false)
    private CodeFunction caller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "callee_id")
    private CodeFunction callee;

    @Column(nullable = false, length = 255)
    private String calleeName;

    @Column(length = 255)
    private String targetClassName;

    private Integer lineNumber;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isResolved = false;

    @Column(length = 50)
    @Builder.Default
    private String callType = "DIRECT";
}
