package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Lab 2: quy tắc kiến trúc — lõi (model, core, store, service) không phụ thuộc Spring hay lớp web. */
class ArchitectureRulesTest {
    private static List<Path> sources(String pkg) throws IOException {
        Path dir = Path.of("src/main/java/vn/phenikaa/minipay", pkg);
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.walk(dir)) { return s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList()); }
    }

    @Test void coreLayersDoNotDependOnSpringOrWeb() throws IOException {
        for (String pkg : List.of("model", "core", "store", "service", "cli")) {
            for (Path p : sources(pkg)) {
                String src = Files.readString(p);
                assertFalse(src.contains("import org.springframework"), p + " must not import Spring");
                assertFalse(src.contains("vn.phenikaa.minipay.web"), p + " must not depend on web layer");
            }
        }
    }

    @Test void onlyStoreLayerTouchesJdbc() throws IOException {
        for (String pkg : List.of("model", "core", "service", "cli", "web")) {
            for (Path p : sources(pkg)) {
                String src = Files.readString(p);
                assertFalse(src.contains("import java.sql.") && !src.contains("import java.sql.SQLException;") , p + " must not use JDBC directly");
            }
        }
    }
}
