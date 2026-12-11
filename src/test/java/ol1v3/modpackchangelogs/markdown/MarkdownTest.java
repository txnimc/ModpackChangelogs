package ol1v3.modpackchangelogs.markdown;

import ol1v3.modpackchangelogs.markdown.Markdown.Block;
import ol1v3.modpackchangelogs.markdown.Markdown.Heading;
import ol1v3.modpackchangelogs.markdown.Markdown.Image;
import ol1v3.modpackchangelogs.markdown.Markdown.Item;
import ol1v3.modpackchangelogs.markdown.Markdown.Paragraph;
import ol1v3.modpackchangelogs.markdown.Markdown.Run;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkdownTest {
    @Test
    void changelogShape() {
        List<Block> blocks = Markdown.parse("""
            # [Ocean Update] [Hotfix]

            This update adds Hybrid Aquatic,
            an ocean overhaul.

            ## Mod Changes

             - 🟢 Added [Hybrid API [HAPI]](https://www.curseforge.com/minecraft/mc-mods/hybrid-api) (by HybridLabs)
             - 🔵 Updated 51 mods
               - nested **bold** and *italic*

            ---
            ![img](https://media.forgecdn.net/a.png)
            > quoted `code`
            """);
        assertEquals(9, blocks.size(), blocks.toString());
        Heading h1 = assertInstanceOf(Heading.class, blocks.get(0));
        assertEquals(1, h1.level());
        assertEquals("[Ocean Update] [Hotfix]", text(h1.runs()));
        Paragraph p = assertInstanceOf(Paragraph.class, blocks.get(1));
        assertEquals("This update adds Hybrid Aquatic, an ocean overhaul.", text(p.runs()));
        Item added = assertInstanceOf(Item.class, blocks.get(3));
        assertEquals(0, added.depth());
        assertTrue(added.runs().get(0).isDot());
        assertEquals(0x55C254, added.runs().get(0).dot());
        Run link = added.runs().stream().filter(r -> r.link() != null).findFirst().orElseThrow();
        assertEquals("Hybrid API [HAPI]", link.text());
        assertEquals("https://www.curseforge.com/minecraft/mc-mods/hybrid-api", link.link());
        Item nested = assertInstanceOf(Item.class, blocks.get(5));
        assertEquals(1, nested.depth());
        assertTrue(nested.runs().stream().anyMatch(r -> r.bold() && r.text().equals("bold")));
        assertTrue(nested.runs().stream().anyMatch(r -> r.italic() && r.text().equals("italic")));
        assertInstanceOf(Markdown.Rule.class, blocks.get(6));
        Image image = assertInstanceOf(Image.class, blocks.get(7));
        assertEquals("https://media.forgecdn.net/a.png", image.url());
    }

    @Test
    void snakeCaseAndBareUrls() {
        List<Run> runs = Markdown.inline("set max_entity_count, see https://lunapixel.studio/discord.");
        assertEquals("set max_entity_count, see https://lunapixel.studio/discord.", text(runs));
        Run url = runs.stream().filter(r -> r.link() != null).findFirst().orElseThrow();
        assertEquals("https://lunapixel.studio/discord", url.link());
        assertNull(runs.get(0).link());
    }

    @Test
    void numberedAndContinuation() {
        List<Block> blocks = Markdown.parse("1. first\n   still first\n2) second");
        assertEquals(2, blocks.size());
        Item first = (Item) blocks.get(0);
        assertEquals(1, first.number());
        assertEquals("first still first", text(first.runs()));
        assertEquals(2, ((Item) blocks.get(1)).number());
    }

    private static String text(List<Run> runs) {
        StringBuilder out = new StringBuilder();
        runs.forEach(r -> out.append(r.text()));
        return out.toString();
    }
}
