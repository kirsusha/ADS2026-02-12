package by.it.group551001.kirinskaya.lesson15;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class SourceScannerA {

    public static void main(String[] args) throws IOException {
        String src = System.getProperty("user.dir")
                + File.separator + "src" + File.separator;

        Path srcPath = Path.of(src);
        if (!Files.exists(srcPath)) {
            System.err.println("Directory not found: " + src);
            return;
        }

        List<Path> files;
        try (Stream<Path> stream = Files.walk(srcPath)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .collect(Collectors.toList());
        }

        List<FileInfo> results = files.parallelStream()
                .map(p -> processFile(p, srcPath))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        results.sort(Comparator
                .comparingInt((FileInfo f) -> f.size)
                .thenComparing(f -> f.relPath));

        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(System.out, StandardCharsets.UTF_8), 1 << 16)) {
            for (FileInfo f : results) {
                w.write(Integer.toString(f.size));
                w.write(' ');
                w.write(f.relPath);
                w.write('\n');
            }
        }
    }

    private static FileInfo processFile(Path file, Path srcPath) {
        String text;
        try {
            text = Files.readString(file);
        } catch (IOException e) {
            return null;
        }

        if (text.contains("@Test") || text.contains("org.junit.Test")) {
            return null;
        }

        String processed = processText(text);
        int size = utf8Length(processed);
        String relPath = srcPath.relativize(file).toString();
        return new FileInfo(size, relPath);
    }

    private static String processText(String text) {
        int len = text.length();
        StringBuilder sb = new StringBuilder(len);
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
            if (!isPackageOrImport(text, lineStart, lineEnd)) {
                sb.append(text, lineStart, lineEnd);
                sb.append(text, nlStart, i);
            }
        }
        return trimLowChars(sb);
    }

    private static boolean isPackageOrImport(String text, int start, int end) {
        int i = start;
        while (i < end && text.charAt(i) <= 32) {
            i++;
        }
        int wordStart = i;
        while (i < end && text.charAt(i) > 32 && text.charAt(i) != ';') {
            i++;
        }
        if (wordStart == i) {
            return false;
        }
        String word = text.substring(wordStart, i);
        return word.equals("package") || word.equals("import");
    }

    private static String trimLowChars(CharSequence s) {
        int start = 0;
        int end = s.length();
        while (start < end && s.charAt(start) < 33) {
            start++;
        }
        while (end > start && s.charAt(end - 1) < 33) {
            end--;
        }
        return s.subSequence(start, end).toString();
    }

    private static int utf8Length(CharSequence s) {
        int count = 0;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            if (c < 0x80) {
                count += 1;
            } else if (c < 0x800) {
                count += 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < len
                    && Character.isLowSurrogate(s.charAt(i + 1))) {
                count += 4;
                i++;
            } else {
                count += 3;
            }
        }
        return count;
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
