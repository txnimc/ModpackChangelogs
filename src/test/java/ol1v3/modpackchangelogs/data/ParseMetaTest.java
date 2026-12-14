package ol1v3.modpackchangelogs.data;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParseMetaTest {
    private static List<String> ids(String json) {
        return Changelogs.parseMeta(json).stream().map(PackVersion::id).toList();
    }

    @Test
    void plainNames() {
        assertEquals(List.of("1.7"), ids("{\"versions\": [\"1.7\"], \"latest\": \"1.7\"}"));
        assertEquals(List.of("1.7", "1.8", "2"), ids("{\"versions\": [\"1.7\", \"1.8\", 2]}"));
    }

    @Test
    void objectsSortedByDate() {
        assertEquals(List.of("1", "2"), ids("{\"versions\": [{\"id\": \"2\", \"releasedAt\": 20}, {\"id\": \"1\", \"releasedAt\": 10}]}"));
    }

    @Test
    void mixedKeepsTheFilesOrder() {
        assertEquals(List.of("1.7", "1.8"), ids("{\"versions\": [\"1.7\", {\"id\": \"1.8\", \"releasedAt\": 10, \"updateType\": \"Minor\"}, null]}"));
    }
}
