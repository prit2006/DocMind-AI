package com.substring.docmind.service.visualizer.analyzer;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.resolution.declarations.ResolvedConstructorDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.substring.docmind.entity.visualizer.ComponentType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Slf4j
@Component
public class JavaLanguageAnalyzer implements LanguageAnalyzer {

    private static final int MAX_SNIPPET_LENGTH = 4000;

    @Override
    public String getLanguageName() {
        return "Java";
    }

    @Override
    public boolean supports(Path file) {
        return file.getFileName().toString().toLowerCase().endsWith(".java");
    }

    @Override
    public AnalysisResult analyze(Path rootDir, List<Path> files) {
        AnalysisResult result = AnalysisResult.builder().language("Java").build();
        if (files == null || files.isEmpty()) {
            return result;
        }

        CombinedTypeSolver typeSolver = new CombinedTypeSolver();
        typeSolver.add(new ReflectionTypeSolver(false));
        addSourceRoots(rootDir, typeSolver);

        ParserConfiguration config = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                .setSymbolResolver(new JavaSymbolSolver(typeSolver));
        JavaParser parser = new JavaParser(config);

        for (Path file : files) {
            String relPath = rootDir.relativize(file).toString().replace('\\', '/');
            int fileFuncCount = 0;
            try {
                ParseResult<CompilationUnit> parseResult = parser.parse(file);
                if (parseResult.getResult().isEmpty()) {
                    continue;
                }
                CompilationUnit cu = parseResult.getResult().get();
                String packageName = cu.getPackageDeclaration()
                        .map(pd -> pd.getNameAsString())
                        .orElse("");

                List<ClassOrInterfaceDeclaration> classes = cu.findAll(ClassOrInterfaceDeclaration.class);
                for (ClassOrInterfaceDeclaration cls : classes) {
                    String className = cls.getNameAsString();
                    String fullClassName = packageName.isEmpty() ? className : packageName + "." + className;
                    result.getClasses().add(fullClassName);

                    ComponentType componentType = detectComponentType(cls, className);

                    // Constructors
                    for (ConstructorDeclaration ctor : cls.getConstructors()) {
                        String sig = buildConstructorSignature(fullClassName, ctor);
                        int startLine = ctor.getBegin().map(p -> p.line).orElse(1);
                        int endLine = ctor.getEnd().map(p -> p.line).orElse(startLine);

                        result.getFunctions().add(ParsedFunction.builder()
                                .name(className)
                                .signature(sig)
                                .className(className)
                                .packageName(packageName)
                                .filePath(relPath)
                                .language("Java")
                                .lineNumber(startLine)
                                .endLineNumber(endLine)
                                .componentType(componentType)
                                .sourceSnippet(truncate(ctor.toString()))
                                .build());
                        fileFuncCount++;

                        extractCallsFromNode(ctor, sig, relPath, className, result.getCalls());
                    }

                    // Methods
                    for (MethodDeclaration method : cls.getMethods()) {
                        String sig = buildMethodSignature(fullClassName, method);
                        int startLine = method.getBegin().map(p -> p.line).orElse(1);
                        int endLine = method.getEnd().map(p -> p.line).orElse(startLine);

                        result.getFunctions().add(ParsedFunction.builder()
                                .name(method.getNameAsString())
                                .signature(sig)
                                .className(className)
                                .packageName(packageName)
                                .filePath(relPath)
                                .language("Java")
                                .lineNumber(startLine)
                                .endLineNumber(endLine)
                                .componentType(componentType)
                                .sourceSnippet(truncate(method.toString()))
                                .build());
                        fileFuncCount++;

                        extractCallsFromNode(method, sig, relPath, className, result.getCalls());
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to parse Java file {}: {}", relPath, e.getMessage());
            }
            result.getFileFunctionCounts().put(relPath, fileFuncCount);
        }

        return result;
    }

    private void addSourceRoots(Path rootDir, CombinedTypeSolver typeSolver) {
        try (var stream = Files.walk(rootDir, 4)) {
            stream.filter(Files::isDirectory)
                    .filter(p -> p.endsWith("src/main/java") || p.equals(rootDir))
                    .forEach(p -> {
                        try {
                            typeSolver.add(new JavaParserTypeSolver(p));
                        } catch (Exception ignored) {
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    private void extractCallsFromNode(
            Node bodyNode,
            String callerSig,
            String callerFilePath,
            String currentClassName,
            List<ParsedCall> calls
    ) {
        for (MethodCallExpr mce : bodyNode.findAll(MethodCallExpr.class)) {
            int line = mce.getBegin().map(p -> p.line).orElse(1);
            String calleeName = mce.getNameAsString();
            String targetClassName = null;
            String targetSignature = null;

            try {
                ResolvedMethodDeclaration resolved = mce.resolve();
                targetClassName = resolved.declaringType().getClassName();
                targetSignature = resolved.getQualifiedSignature();
            } catch (Exception e) {
                if (mce.getScope().isPresent()) {
                    String scope = mce.getScope().get().toString();
                    if (!scope.equals("this") && !scope.equals("super")) {
                        targetClassName = sanitizeScope(scope);
                    } else {
                        targetClassName = currentClassName;
                    }
                } else {
                    targetClassName = currentClassName;
                }
            }

            calls.add(ParsedCall.builder()
                    .callerSignature(callerSig)
                    .callerFilePath(callerFilePath)
                    .calleeName(calleeName)
                    .targetClassName(targetClassName)
                    .targetSignature(targetSignature)
                    .lineNumber(line)
                    .callType("METHOD_CALL")
                    .build());
        }

        for (ObjectCreationExpr oce : bodyNode.findAll(ObjectCreationExpr.class)) {
            int line = oce.getBegin().map(p -> p.line).orElse(1);
            String typeName = oce.getType().getNameAsString();
            String targetSignature = null;
            try {
                ResolvedConstructorDeclaration resolved = oce.resolve();
                targetSignature = resolved.getQualifiedSignature();
            } catch (Exception ignored) {
            }

            calls.add(ParsedCall.builder()
                    .callerSignature(callerSig)
                    .callerFilePath(callerFilePath)
                    .calleeName(typeName)
                    .targetClassName(typeName)
                    .targetSignature(targetSignature)
                    .lineNumber(line)
                    .callType("CONSTRUCTOR_CALL")
                    .build());
        }
    }

    private ComponentType detectComponentType(ClassOrInterfaceDeclaration cls, String className) {
        for (var ann : cls.getAnnotations()) {
            String name = ann.getNameAsString();
            if (name.equals("RestController") || name.equals("Controller")) {
                return ComponentType.CONTROLLER;
            }
            if (name.equals("Service")) {
                return ComponentType.SERVICE;
            }
            if (name.equals("Repository")) {
                return ComponentType.REPOSITORY;
            }
            if (name.equals("Component") || name.equals("Configuration")) {
                return ComponentType.UTILITY;
            }
        }
        String lower = className.toLowerCase();
        if (lower.endsWith("controller")) return ComponentType.CONTROLLER;
        if (lower.endsWith("service") || lower.endsWith("serviceimpl")) return ComponentType.SERVICE;
        if (lower.endsWith("repository") || lower.endsWith("dao")) return ComponentType.REPOSITORY;
        if (lower.endsWith("util") || lower.endsWith("utils") || lower.endsWith("helper")) return ComponentType.UTILITY;
        return ComponentType.OTHER;
    }

    private String buildMethodSignature(String fullClassName, MethodDeclaration method) {
        String params = method.getParameters().stream()
                .map(p -> p.getType().asString())
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        return fullClassName + "." + method.getNameAsString() + "(" + params + ")";
    }

    private String buildConstructorSignature(String fullClassName, ConstructorDeclaration ctor) {
        String params = ctor.getParameters().stream()
                .map(p -> p.getType().asString())
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        return fullClassName + "." + ctor.getNameAsString() + "(" + params + ")";
    }

    private String sanitizeScope(String scope) {
        if (scope.contains(".")) {
            String[] parts = scope.split("\\.");
            return parts[parts.length - 1];
        }
        if (scope.length() > 60) {
            return scope.substring(0, 60);
        }
        return scope;
    }

    private String truncate(String s) {
        if (s == null) return "";
        return s.length() > MAX_SNIPPET_LENGTH ? s.substring(0, MAX_SNIPPET_LENGTH) + "\n// ... truncated" : s;
    }
}
