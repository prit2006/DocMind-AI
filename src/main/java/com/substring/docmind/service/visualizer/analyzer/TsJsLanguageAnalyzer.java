package com.substring.docmind.service.visualizer.analyzer;

import com.substring.docmind.entity.visualizer.ComponentType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class TsJsLanguageAnalyzer implements LanguageAnalyzer {

    private static final int MAX_SNIPPET_LENGTH = 4000;

    private static final Pattern IMPORT_PATTERN = Pattern.compile(
            "import\\s+(?:\\{([^}]+)\\}|([A-Za-z_$][A-Za-z0-9_$]*))\\s+from\\s+['\"]([^'\"]+)['\"]"
    );
    private static final Pattern CLASS_PATTERN = Pattern.compile(
            "(?:export\\s+(?:default\\s+)?)?class\\s+([A-Za-z_$][A-Za-z0-9_$]*)"
    );
    private static final Pattern FUNCTION_DECL_PATTERN = Pattern.compile(
            "(?:export\\s+(?:default\\s+)?)?(?:async\\s+)?function\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(([^)]*)\\)"
    );
    private static final Pattern ARROW_FUNC_PATTERN = Pattern.compile(
            "(?:export\\s+)?(?:const|let|var)\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*(?::[^=]+)?=\\s*(?:async\\s+)?\\(([^)]*)\\)\\s*(?::[^=]+)?=>"
    );
    private static final Pattern CLASS_METHOD_PATTERN = Pattern.compile(
            "^\\s*(?:public|private|protected|static|async|\\s)*([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(([^)]*)\\)\\s*(?::\\s*[^{]+)?\\{"
    );
    private static final Pattern CALL_PATTERN = Pattern.compile(
            "(?:([A-Za-z_$][A-Za-z0-9_$]*)\\.)?([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\("
    );

    private static final Set<String> JS_KEYWORDS = Set.of(
            "if", "for", "while", "switch", "catch", "function", "return", "typeof",
            "new", "super", "import", "export", "await", "throw", "console", "require"
    );

    @Override
    public String getLanguageName() {
        return "TypeScript/JavaScript";
    }

    @Override
    public boolean supports(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return (name.endsWith(".ts") || name.endsWith(".tsx") || name.endsWith(".js") || name.endsWith(".jsx"))
                && !name.endsWith(".d.ts");
    }

    @Override
    public AnalysisResult analyze(Path rootDir, List<Path> files) {
        AnalysisResult result = AnalysisResult.builder().language("TypeScript/JavaScript").build();
        if (files == null || files.isEmpty()) {
            return result;
        }

        for (Path file : files) {
            String relPath = rootDir.relativize(file).toString().replace('\\', '/');
            String lang = (relPath.endsWith(".ts") || relPath.endsWith(".tsx")) ? "TypeScript" : "JavaScript";
            int fileFuncCount = 0;

            try {
                List<String> lines = Files.readAllLines(file);
                String content = String.join("\n", lines);

                Map<String, String> importedSymbols = extractImports(content);
                String currentClass = extractPrimaryClass(content);
                if (currentClass != null) {
                    result.getClasses().add(currentClass);
                }

                ComponentType defaultType = detectComponentType(relPath, currentClass);
                String packageName = relPath.contains("/") ? relPath.substring(0, relPath.lastIndexOf('/')) : "";

                List<FunctionBlock> blocks = extractFunctionBlocks(lines, currentClass, relPath);
                for (FunctionBlock block : blocks) {
                    String sig = (block.className != null ? block.className + "." : relPath + ":")
                            + block.name + "(" + block.params + ")";

                    result.getFunctions().add(ParsedFunction.builder()
                            .name(block.name)
                            .signature(sig)
                            .className(block.className != null ? block.className : getFileBaseName(relPath))
                            .packageName(packageName)
                            .filePath(relPath)
                            .language(lang)
                            .lineNumber(block.startLine)
                            .endLineNumber(block.endLine)
                            .componentType(defaultType)
                            .sourceSnippet(truncate(block.snippet))
                            .build());
                    fileFuncCount++;

                    extractCallsFromBlock(block, sig, relPath, importedSymbols, result.getCalls());
                }
            } catch (Exception e) {
                log.warn("Failed to parse TS/JS file {}: {}", relPath, e.getMessage());
            }
            result.getFileFunctionCounts().put(relPath, fileFuncCount);
        }

        return result;
    }

    private Map<String, String> extractImports(String content) {
        Map<String, String> imports = new HashMap<>();
        Matcher m = IMPORT_PATTERN.matcher(content);
        while (m.find()) {
            String named = m.group(1);
            String def = m.group(2);
            String fromPath = m.group(3);
            if (named != null) {
                for (String part : named.split(",")) {
                    String clean = part.trim().replaceAll("\\s+as\\s+.*", "");
                    if (!clean.isEmpty()) {
                        imports.put(clean, fromPath);
                    }
                }
            }
            if (def != null && !def.isBlank()) {
                imports.put(def.trim(), fromPath);
            }
        }
        return imports;
    }

    private String extractPrimaryClass(String content) {
        Matcher m = CLASS_PATTERN.matcher(content);
        return m.find() ? m.group(1) : null;
    }

    private List<FunctionBlock> extractFunctionBlocks(List<String> lines, String currentClass, String relPath) {
        List<FunctionBlock> blocks = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String name = null;
            String params = "";
            String cls = null;

            Matcher fnMatcher = FUNCTION_DECL_PATTERN.matcher(line);
            Matcher arrowMatcher = ARROW_FUNC_PATTERN.matcher(line);
            Matcher methodMatcher = currentClass != null ? CLASS_METHOD_PATTERN.matcher(line) : null;

            if (fnMatcher.find()) {
                name = fnMatcher.group(1);
                params = fnMatcher.group(2).trim();
            } else if (arrowMatcher.find()) {
                name = arrowMatcher.group(1);
                params = arrowMatcher.group(2).trim();
            } else if (methodMatcher != null && methodMatcher.find()) {
                String candidate = methodMatcher.group(1);
                if (!JS_KEYWORDS.contains(candidate)) {
                    name = candidate;
                    params = methodMatcher.group(2).trim();
                    cls = currentClass;
                }
            }

            if (name != null) {
                int endIdx = findBlockEnd(lines, i);
                String snippet = String.join("\n", lines.subList(i, Math.min(endIdx + 1, lines.size())));
                blocks.add(new FunctionBlock(name, params, cls, i + 1, endIdx + 1, snippet, lines.subList(i, Math.min(endIdx + 1, lines.size()))));
                i = endIdx; // skip inner lines of this block
            }
        }
        return blocks;
    }

    private int findBlockEnd(List<String> lines, int startIdx) {
        int braceDepth = 0;
        boolean foundOpen = false;
        for (int i = startIdx; i < lines.size(); i++) {
            String line = lines.get(i);
            for (char c : line.toCharArray()) {
                if (c == '{') {
                    braceDepth++;
                    foundOpen = true;
                } else if (c == '}') {
                    braceDepth--;
                    if (foundOpen && braceDepth <= 0) {
                        return i;
                    }
                }
            }
        }
        return Math.min(startIdx + 20, lines.size() - 1);
    }

    private void extractCallsFromBlock(
            FunctionBlock block,
            String callerSig,
            String callerFilePath,
            Map<String, String> importedSymbols,
            List<ParsedCall> calls
    ) {
        for (int offset = 1; offset < block.blockLines.size(); offset++) {
            String line = block.blockLines.get(offset);
            int lineNum = block.startLine + offset;
            Matcher m = CALL_PATTERN.matcher(line);
            while (m.find()) {
                String receiver = m.group(1);
                String callee = m.group(2);
                if (JS_KEYWORDS.contains(callee) || callee.equals(block.name)) {
                    continue;
                }
                String targetClass = receiver != null ? receiver : importedSymbols.getOrDefault(callee, null);
                calls.add(ParsedCall.builder()
                        .callerSignature(callerSig)
                        .callerFilePath(callerFilePath)
                        .calleeName(callee)
                        .targetClassName(targetClass)
                        .lineNumber(lineNum)
                        .callType("FUNCTION_CALL")
                        .build());
            }
        }
    }

    private ComponentType detectComponentType(String relPath, String className) {
        String lower = (relPath + " " + (className != null ? className : "")).toLowerCase();
        if (lower.contains("controller") || lower.contains("pages/") || lower.contains("route")) {
            return ComponentType.CONTROLLER;
        }
        if (lower.contains("service") || lower.contains("api") || lower.contains("store")) {
            return ComponentType.SERVICE;
        }
        if (lower.contains("repo") || lower.contains("dao") || lower.contains("model")) {
            return ComponentType.REPOSITORY;
        }
        if (lower.contains("util") || lower.contains("helper") || lower.contains("hook")) {
            return ComponentType.UTILITY;
        }
        return ComponentType.OTHER;
    }

    private String getFileBaseName(String relPath) {
        String file = relPath.contains("/") ? relPath.substring(relPath.lastIndexOf('/') + 1) : relPath;
        int dot = file.lastIndexOf('.');
        return dot > 0 ? file.substring(0, dot) : file;
    }

    private String truncate(String s) {
        if (s == null) return "";
        return s.length() > MAX_SNIPPET_LENGTH ? s.substring(0, MAX_SNIPPET_LENGTH) + "\n// ... truncated" : s;
    }

    private record FunctionBlock(
            String name,
            String params,
            String className,
            int startLine,
            int endLine,
            String snippet,
            List<String> blockLines
    ) {}
}
