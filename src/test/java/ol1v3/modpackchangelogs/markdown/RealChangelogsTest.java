package ol1v3.modpackchangelogs.markdown;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** Every changelog of a local clone of a changelog repository parses (set MPC_REPO to the clone; skipped without). */
class RealChangelogsTest {
    @Test
    void parsesAll() throws Exception {
        String repo = System.getenv("MPC_REPO");
        if (repo == null) return;
        try (Stream<Path> files = Files.walk(Path.of(repo))) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith("changelog.txt"))::iterator) {
                String text = Files.readString(file);
                if (!text.isBlank()) assertFalse(Markdown.parse(text).isEmpty(), file.toString());
            }
        }
    }
}
