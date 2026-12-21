package com.substring.docmind.visualizer;

import com.substring.docmind.entity.visualizer.ComponentType;
import com.substring.docmind.service.visualizer.analyzer.AnalysisResult;
import com.substring.docmind.service.visualizer.analyzer.JavaLanguageAnalyzer;
import com.substring.docmind.service.visualizer.analyzer.TsJsLanguageAnalyzer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LanguageAnalyzerTest {

    @TempDir
    Path tempDir;

    private final JavaLanguageAnalyzer javaAnalyzer = new JavaLanguageAnalyzer();
    private final TsJsLanguageAnalyzer tsJsAnalyzer = new TsJsLanguageAnalyzer();

    @Test
    void javaAnalyzer_detectsMethodsCallsOverloadsAndCircularCalls() throws Exception {
        Path srcDir = tempDir.resolve("src/main/java/com/example");
        Files.createDirectories(srcDir);

        Path controllerFile = srcDir.resolve("UserController.java");
        Files.writeString(controllerFile, """
                package com.example;
                @RestController
                public class UserController {
                    private final UserService userService = new UserService();
                    public void handleRequest() {
                        userService.processUser("a");
                        userService.processUser("a", 1);
                        unknownExternalCall();
                    }
                }
                """);

        Path serviceFile = srcDir.resolve("UserService.java");
        Files.writeString(serviceFile, """
                package com.example;
                @Service
                public class UserService {
                    public void processUser(String name) {
                        pingA();
                    }
                    public void processUser(String name, int age) {}
                    public void pingA() { pingB(); }
                    public void pingB() { pingA(); }
                }
                """);

        AnalysisResult result = javaAnalyzer.analyze(tempDir, List.of(controllerFile, serviceFile));

        assertEquals("Java", result.getLanguage());
        assertTrue(result.getFunctions().stream().anyMatch(f ->
                f.getName().equals("handleRequest") && f.getComponentType() == ComponentType.CONTROLLER));
        assertTrue(result.getFunctions().stream().filter(f -> f.getName().equals("processUser")).count() == 2);
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("processUser")));
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("pingA")));
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("pingB")));
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("unknownExternalCall")));
    }

    @Test
    void tsJsAnalyzer_detectsFunctionsArrowFunctionsAndCalls() throws Exception {
        Path tsFile = tempDir.resolve("authService.ts");
        Files.writeString(tsFile, """
                import { validateToken } from './tokenUtil';

                export function authenticateUser(token: string) {
                    return validateToken(token);
                }

                export const loadDashboard = async (userId: number) => {
                    authenticateUser("abc");
                    return fetchProfile(userId);
                };
                """);

        AnalysisResult result = tsJsAnalyzer.analyze(tempDir, List.of(tsFile));

        assertEquals(2, result.getFunctions().size());
        assertTrue(result.getFunctions().stream().anyMatch(f -> f.getName().equals("authenticateUser")));
        assertTrue(result.getFunctions().stream().anyMatch(f -> f.getName().equals("loadDashboard")));
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("validateToken")));
        assertTrue(result.getCalls().stream().anyMatch(c -> c.getCalleeName().equals("authenticateUser")));
    }

    @Test
    void analyzers_handleEmptyFileList() {
        AnalysisResult javaRes = javaAnalyzer.analyze(tempDir, List.of());
        AnalysisResult tsRes = tsJsAnalyzer.analyze(tempDir, List.of());

        assertTrue(javaRes.getFunctions().isEmpty());
        assertTrue(tsRes.getFunctions().isEmpty());
    }
}
