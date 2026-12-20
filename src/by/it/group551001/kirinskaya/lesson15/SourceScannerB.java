package by.it.group551001.kirinskaya.lesson15;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class SourceScannerB {

    public static void main(String[] args) throws IOException {
        String src = System.getProperty("user.dir")
                + File.separator + "src" + File.separator;

        Path srcPath = Path.of(src);
        if (!Files.exists(srcPath)) {
            System.err.println("Directory not found: " + src);
            return;
        }

        List<FileInfo> results = new ArrayList<>();

        try (Stream<Path> stream = Files.walk(srcPath)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .forEach(p -> processFile(p, srcPath, results));
        }

        results.sort(Comparator
                .comparingInt((FileInfo f) -> f.size)
                .thenComparing(f -> f.relPath));

        StringBuilder sb = new StringBuilder();
        for (FileInfo f : results) {
            sb.append(f.size).append(' ').append(f.relPath).append('\n');
        }
        System.out.print(sb);
    }

    private static void processFile(Path file, Path srcPath, List<FileInfo> results) {
        String text;
        try {
            text = Files.readString(file);
        } catch (IOException e) {
            return;
        }

        if (text.contains("@Test") || text.contains("org.junit.Test")) {
            return;
        }

        String processed = processText(text);
        int size = processed.getBytes(StandardCharsets.UTF_8).length;

        String relPath = srcPath.relativize(file).toString();
        results.add(new FileInfo(size, relPath));
    }

    private static String processText(String text) {
        String noPackageImports = removePackageAndImports(text);
        String noComments = removeComments(noPackageImports);
        String trimmed = trimLowChars(noComments);
        return removeEmptyLines(trimmed);
    }

    private static String removePackageAndImports(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        int i = 0;
        while (i < len) {
            int lineStart = i;
            while (i < len && text.charAt(i) != '\n' && text.charAt(i) != '\r') {
                i++;
            }
            int lineEnd = i;
            int nlStart = i;
            while (i < len && (text.charAt(i) == '\n' || text.charAt(i) == '\r')) {
                i++;
            }
            String line = text.substring(lineStart, lineEnd);
            if (!isPackageOrImport(line)) {
                sb.append(line);
                sb.append(text, nlStart, i);
            }
        }
        return sb.toString();
    }

    private static boolean isPackageOrImport(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        int j = 0;
        while (j < trimmed.length()
                && !Character.isWhitespace(trimmed.charAt(j))
                && trimmed.charAt(j) != ';') {
            j++;
        }
        String firstWord = trimmed.substring(0, j);
        return firstWord.equals("package") || firstWord.equals("import");
    }

    private static String removeComments(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        int i = 0;
        while (i < len) {
            char c = text.charAt(i);
            char next = (i + 1 < len) ? text.charAt(i + 1) : '\0';

            if (c == '"') {
                sb.append(c);
                i++;
                while (i < len) {
                    char d = text.charAt(i);
                    sb.append(d);
                    i++;
                    if (d == '\\' && i < len) {
                        sb.append(text.charAt(i));
                        i++;
                    } else if (d == '"') {
                        break;
                    }
                }
                continue;
            }

            if (c == '\'') {
                sb.append(c);
                i++;
                while (i < len) {
                    char d = text.charAt(i);
                    sb.append(d);
                    i++;
                    if (d == '\\' && i < len) {
                        sb.append(text.charAt(i));
                        i++;
                    } else if (d == '\'') {
                        break;
                    }
                }
                continue;
            }

            if (c == '/' && next == '/') {
                i += 2;
                while (i < len && text.charAt(i) != '\n' && text.charAt(i) != '\r') {
                    i++;
                }
                continue;
            }

            if (c == '/' && next == '*') {
                i += 2;
                while (i < len) {
                    if (text.charAt(i) == '*' && i + 1 < len && text.charAt(i + 1) == '/') {
                        i += 2;
                        break;
                    }
                    i++;
                }
                continue;
            }

            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    private static String trimLowChars(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && s.charAt(start) < 33) {
            start++;
        }
        while (end > start && s.charAt(end - 1) < 33) {
            end--;
        }
        return s.substring(start, end);
    }

    private static String removeEmptyLines(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        int len = text.length();
        int i = 0;
        while (i < len) {
            int lineStart = i;
            while (i < len && text.charAt(i) != '\n' && text.charAt(i) != '\r') {
                i++;
            }
            int lineEnd = i;
            int nlStart = i;
            while (i < len && (text.charAt(i) == '\n' || text.charAt(i) == '\r')) {
                i++;
            }

            boolean empty = true;
            for (int k = lineStart; k < lineEnd; k++) {
                if (text.charAt(k) >= 33) {
                    empty = false;
                    break;
                }
            }
            if (!empty) {
                sb.append(text, lineStart, lineEnd);
                sb.append(text, nlStart, i);
            }
        }
        return trimLowChars(sb.toString());
    }

    private static class FileInfo {
        final int size;
        final String relPath;

        FileInfo(int size, String relPath) {
            this.size = size;
            this.relPath = relPath;
        }
    }
}
