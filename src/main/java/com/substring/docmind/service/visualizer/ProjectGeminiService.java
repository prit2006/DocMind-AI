package com.substring.docmind.service.visualizer;

import com.substring.docmind.dto.visualizer.ExplainFunctionRequest;
import com.substring.docmind.dto.visualizer.ExplainFunctionResponse;
import com.substring.docmind.entity.User;
import com.substring.docmind.entity.visualizer.CodeFunction;
import com.substring.docmind.entity.visualizer.CodeProject;
import com.substring.docmind.entity.visualizer.FunctionCall;
import com.substring.docmind.entity.visualizer.GeminiUsageLog;
import com.substring.docmind.exception.ResourceNotFoundException;
import com.substring.docmind.repository.visualizer.CodeFunctionRepository;
import com.substring.docmind.repository.visualizer.CodeProjectRepository;
import com.substring.docmind.repository.visualizer.FunctionCallRepository;
import com.substring.docmind.repository.visualizer.GeminiUsageLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProjectGeminiService {

    private final CodeProjectRepository projectRepository;
    private final CodeFunctionRepository functionRepository;
    private final FunctionCallRepository callRepository;
    private final GeminiUsageLogRepository geminiUsageLogRepository;
    private final ProjectManagementService projectManagementService;
    private final ChatClient chatClient;

    public ProjectGeminiService(
            CodeProjectRepository projectRepository,
            CodeFunctionRepository functionRepository,
            FunctionCallRepository callRepository,
            GeminiUsageLogRepository geminiUsageLogRepository,
            ProjectManagementService projectManagementService,
            ObjectProvider<ChatClient.Builder> chatClientBuilderProvider
    ) {
        this.projectRepository = projectRepository;
        this.functionRepository = functionRepository;
        this.callRepository = callRepository;
        this.geminiUsageLogRepository = geminiUsageLogRepository;
        this.projectManagementService = projectManagementService;
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        this.chatClient = builder != null ? builder.build() : null;
    }

    @Transactional
    public ExplainFunctionResponse explain(
            Long projectId,
            Long functionId,
            ExplainFunctionRequest request,
            String username
    ) {
        User user = projectManagementService.getUserByUsername(username);
        CodeProject project = projectRepository.findByIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found or access denied"));

        CodeFunction fn = functionRepository.findByIdAndProjectId(functionId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Function not found"));

        String mode = request != null && request.getMode() != null
                ? request.getMode().toUpperCase()
                : "FUNCTION";
        boolean forceRefresh = request != null && request.isForceRefresh();

        // Return cached explanation if available
        if (!forceRefresh && "FUNCTION".equals(mode) && fn.getCachedExplanation() != null && !fn.getCachedExplanation().isBlank()) {
            geminiUsageLogRepository.save(GeminiUsageLog.builder()
                    .user(user)
                    .projectId(projectId)
                    .functionId(functionId)
                    .requestType(mode)
                    .cached(true)
                    .success(true)
                    .build());
            return ExplainFunctionResponse.builder()
                    .functionId(functionId)
                    .mode(mode)
                    .explanation(fn.getCachedExplanation())
                    .cached(true)
                    .totalTokens(0)
                    .build();
        }

        if (!forceRefresh && "ARCHITECTURE".equals(mode) && project.getArchitectureSummary() != null && !project.getArchitectureSummary().isBlank()) {
            geminiUsageLogRepository.save(GeminiUsageLog.builder()
                    .user(user)
                    .projectId(projectId)
                    .functionId(functionId)
                    .requestType(mode)
                    .cached(true)
                    .success(true)
                    .build());
            return ExplainFunctionResponse.builder()
                    .functionId(functionId)
                    .mode(mode)
                    .explanation(project.getArchitectureSummary())
                    .cached(true)
                    .totalTokens(0)
                    .build();
        }

        if (chatClient == null) {
            return ExplainFunctionResponse.builder()
                    .functionId(functionId)
                    .mode(mode)
                    .explanation("Gemini AI is currently unavailable. Static call graph analysis remains fully functional.")
                    .cached(false)
                    .totalTokens(0)
                    .build();
        }

        String prompt = buildMinimalPrompt(project, fn, mode);

        try {
            ChatResponse response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .chatResponse();

            String text = response != null && response.getResult() != null
                    ? response.getResult().getOutput().getText()
                    : "No explanation generated.";

            int promptTokens = 0;
            int completionTokens = 0;
            int totalTokens = 0;
            if (response != null && response.getMetadata() != null && response.getMetadata().getUsage() != null) {
                var usage = response.getMetadata().getUsage();
                promptTokens = usage.getPromptTokens() != null ? usage.getPromptTokens() : 0;
                completionTokens = usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0;
                totalTokens = usage.getTotalTokens() != null ? usage.getTotalTokens() : (promptTokens + completionTokens);
            }

            if ("FUNCTION".equals(mode)) {
                fn.setCachedExplanation(text);
                fn.setExplanationUpdatedAt(LocalDateTime.now());
                functionRepository.save(fn);
            } else if ("ARCHITECTURE".equals(mode)) {
                project.setArchitectureSummary(text);
                projectRepository.save(project);
            }

            geminiUsageLogRepository.save(GeminiUsageLog.builder()
                    .user(user)
                    .projectId(projectId)
                    .functionId(functionId)
                    .requestType(mode)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(totalTokens)
                    .cached(false)
                    .success(true)
                    .build());

            return ExplainFunctionResponse.builder()
                    .functionId(functionId)
                    .mode(mode)
                    .explanation(text)
                    .cached(false)
                    .totalTokens(totalTokens)
                    .build();
        } catch (Exception e) {
            log.warn("Gemini explanation failed for functionId={}: {}", functionId, e.getMessage());
            geminiUsageLogRepository.save(GeminiUsageLog.builder()
                    .user(user)
                    .projectId(projectId)
                    .functionId(functionId)
                    .requestType(mode)
                    .cached(false)
                    .success(false)
                    .errorMessage(e.getMessage() != null && e.getMessage().length() > 450
                            ? e.getMessage().substring(0, 450)
                            : e.getMessage())
                    .build());

            return ExplainFunctionResponse.builder()
                    .functionId(functionId)
                    .mode(mode)
                    .explanation("AI explanation is temporarily unavailable (" + e.getMessage() + ").")
                    .cached(false)
                    .totalTokens(0)
                    .build();
        }
    }

    private String buildMinimalPrompt(CodeProject project, CodeFunction fn, String mode) {
        if ("ARCHITECTURE".equals(mode)) {
            return String.format(
                    "Summarize the architecture of project '%s' in 4-5 concise bullet points. " +
                            "Languages: %s. Files: %d, Classes: %d, Functions: %d, Calls: %d.",
                    project.getName(), project.getLanguages(),
                    project.getTotalFiles(), project.getTotalClasses(),
                    project.getTotalFunctions(), project.getTotalCalls()
            );
        }

        List<FunctionCall> related = callRepository.findByProjectIdAndFunctionId(project.getId(), fn.getId());
        String callers = related.stream()
                .filter(fc -> fc.getCallee() != null && fc.getCallee().getId().equals(fn.getId()))
                .map(fc -> fc.getCaller().getName())
                .distinct()
                .limit(10)
                .collect(Collectors.joining(", "));
        String callees = related.stream()
                .filter(fc -> fc.getCaller().getId().equals(fn.getId()))
                .map(FunctionCall::getCalleeName)
                .distinct()
                .limit(10)
                .collect(Collectors.joining(", "));

        String snippet = fn.getSourceSnippet() != null
                ? (fn.getSourceSnippet().length() > 1500 ? fn.getSourceSnippet().substring(0, 1500) : fn.getSourceSnippet())
                : fn.getSignature();

        if ("FLOW".equals(mode)) {
            return String.format(
                    "Explain the calling flow of `%s` (%s) in 3-4 concise sentences.\nCallers: [%s]\nCalls: [%s]\nCode:\n%s",
                    fn.getSignature(), fn.getComponentType(), callers, callees, snippet
            );
        }
        if ("CLASS".equals(mode)) {
            return String.format(
                    "Explain the role of class `%s` (%s) based on its method `%s` in 3 concise sentences.\nCode:\n%s",
                    fn.getClassName(), fn.getComponentType(), fn.getName(), snippet
            );
        }
        return String.format(
                "Explain what `%s` (%s, %s) does in 3-4 concise sentences.\nCallers: [%s] | Calls: [%s]\nCode:\n%s",
                fn.getSignature(), fn.getLanguage(), fn.getComponentType(), callers, callees, snippet
        );
    }
}
