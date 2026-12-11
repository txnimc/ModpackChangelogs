package ol1v3.modpackchangelogs.markdown;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small markdown reader for changelogs: the parts pack authors write, and nothing the game could not show.
 * Headings, paragraphs, bullet and numbered lists (nested by indent), quotes, rules, code blocks and images; inside
 * text bold, italic, strikethrough, code, links, bare URLs and colored circle emoji. Anything else stays as text.
 * Plain Java, no game classes, so it is unit tested.
 */
public final class Markdown {
    private Markdown() {
    }

    // --- the document ---

    public sealed interface Block permits Heading, Paragraph, Item, Rule, Image, Code {
    }

    /** {@code level} 1 to 6. */
    public record Heading(int level, List<Run> runs) implements Block {
    }

    /** {@code quote} is how many {@code >} it sits in (0 for none). */
    public record Paragraph(List<Run> runs, int quote) implements Block {
    }

    /**
     * A list entry. {@code depth} 0 for the outer list; {@code number} is the item's number in a numbered list, or
     * -1 for a bullet.
     */
    public record Item(int depth, int number, List<Run> runs, int quote) implements Block {
    }

    public record Rule() implements Block {
    }

    public record Image(String url, String alt, String link) implements Block {
    }

    public record Code(List<String> lines) implements Block {
    }

    /** A piece of text with one look. {@code dot} is an RGB color for a circle emoji (the text is then one char). */
    public record Run(String text, boolean bold, boolean italic, boolean strike, boolean code, String link, int dot) {
        Run(String text, Look look) {
            this(text, look.bold, look.italic, look.strike, false, look.link, -1);
        }

        public boolean isDot() {
            return dot >= 0;
        }
    }

    // --- blocks ---

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*?)\\s*#*\\s*$");
    private static final Pattern BULLET = Pattern.compile("^([-*+])\\s+(.*)$");
    private static final Pattern NUMBERED = Pattern.compile("^(\\d{1,9})[.)]\\s+(.*)$");
    private static final Pattern RULE = Pattern.compile("^(?:-\\s*){3,}$|^(?:\\*\\s*){3,}$|^(?:_\\s*){3,}$");
    private static final Pattern IMAGE_LINE = Pattern.compile("^(?:\\[)?!\\[([^\\]]*)]\\(\\s*<?([^)\\s>]+)>?(?:\\s+\"[^\"]*\")?\\s*\\)(?:]\\(\\s*([^)\\s]+)\\s*\\))?$");
    private static final Pattern HTML_IMAGE = Pattern.compile("^<img\\s[^>]*src=[\"']([^\"']+)[\"'][^>]*>$", Pattern.CASE_INSENSITIVE);

    public static List<Block> parse(String source) {
        List<Block> blocks = new ArrayList<>();
        String[] lines = source.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "    ").split("\n", -1);
        StringBuilder paragraph = null;
        int paragraphQuote = 0;
        // an open list item collects the lines that continue it
        StringBuilder item = null;
        int itemDepth = 0, itemNumber = -1, itemQuote = 0;
        List<Integer> indents = new ArrayList<>();
        List<String> code = null;

        for (int i = 0; i < lines.length; i++) {
            String raw = stripTrailing(lines[i]);
            if (code != null) {
                if (raw.trim().startsWith("```") || raw.trim().startsWith("~~~")) {
                    blocks.add(new Code(List.copyOf(code)));
                    code = null;
                } else code.add(raw);
                continue;
            }
            // quotes: count and strip the > marks
            int quote = 0;
            String line = raw;
            while (true) {
                String t = line.stripLeading();
                if (!t.startsWith(">")) break;
                quote++;
                line = t.substring(1);
                if (line.startsWith(" ")) line = line.substring(1);
            }
            String trimmed = line.trim();
            boolean hardBreak = lines[i].endsWith("  ") || trimmed.endsWith("<br>") || trimmed.endsWith("<br/>");
            if (trimmed.endsWith("<br>")) trimmed = trimmed.substring(0, trimmed.length() - 4).trim();
            if (trimmed.endsWith("<br/>")) trimmed = trimmed.substring(0, trimmed.length() - 5).trim();

            if (trimmed.isEmpty()) {
                flushParagraph(blocks, paragraph, paragraphQuote);
                paragraph = null;
                flushItem(blocks, item, itemDepth, itemNumber, itemQuote);
                item = null;
                continue;
            }
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                flushParagraph(blocks, paragraph, paragraphQuote);
                paragraph = null;
                flushItem(blocks, item, itemDepth, itemNumber, itemQuote);
                item = null;
                code = new ArrayList<>();
                continue;
            }
            Matcher heading = HEADING.matcher(trimmed);
            Matcher bullet = BULLET.matcher(trimmed);
            Matcher numbered = NUMBERED.matcher(trimmed);
            Matcher image = IMAGE_LINE.matcher(trimmed);
            Matcher htmlImage = HTML_IMAGE.matcher(trimmed);
            boolean rule = RULE.matcher(trimmed).matches();
            // "text" then "---" under it is a heading in markdown; changelogs mean a rule more often, so: a rule
            if (heading.matches() || rule || image.matches() || htmlImage.matches() || (bullet.matches() && !rule) || numbered.matches()) {
                flushParagraph(blocks, paragraph, paragraphQuote);
                paragraph = null;
                flushItem(blocks, item, itemDepth, itemNumber, itemQuote);
                item = null;
            }
            if (heading.matches()) {
                blocks.add(new Heading(heading.group(1).length(), inline(heading.group(2))));
                indents.clear();
            } else if (rule) {
                blocks.add(new Rule());
                indents.clear();
            } else if (image.matches()) {
                blocks.add(new Image(image.group(2), image.group(1), image.group(3)));
            } else if (htmlImage.matches()) {
                blocks.add(new Image(htmlImage.group(1), "", null));
            } else if (bullet.matches() || numbered.matches()) {
                int indent = line.length() - line.stripLeading().length();
                while (!indents.isEmpty() && indents.get(indents.size() - 1) > indent) indents.remove(indents.size() - 1);
                if (indents.isEmpty() || indents.get(indents.size() - 1) < indent) indents.add(indent);
                itemDepth = Math.min(indents.size() - 1, 6);
                itemNumber = numbered.matches() ? parseNumber(numbered.group(1)) : -1;
                itemQuote = quote;
                item = new StringBuilder(numbered.matches() ? numbered.group(2) : bullet.group(2));
                if (hardBreak) item.append('\n');
            } else if (item != null) {
                // a line under a list item continues it
                if (item.length() > 0 && item.charAt(item.length() - 1) != '\n') item.append(' ');
                item.append(trimmed);
                if (hardBreak) item.append('\n');
            } else {
                if (paragraph != null && paragraphQuote != quote) {
                    flushParagraph(blocks, paragraph, paragraphQuote);
                    paragraph = null;
                }
                if (paragraph == null) {
                    paragraph = new StringBuilder();
                    paragraphQuote = quote;
                    indents.clear();
                } else if (paragraph.charAt(paragraph.length() - 1) != '\n') paragraph.append(' ');
                paragraph.append(trimmed);
                if (hardBreak) paragraph.append('\n');
            }
        }
        if (code != null) blocks.add(new Code(List.copyOf(code)));
        flushParagraph(blocks, paragraph, paragraphQuote);
        flushItem(blocks, item, itemDepth, itemNumber, itemQuote);
        return blocks;
    }

    private static int parseNumber(String digits) {
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private static String stripTrailing(String line) {
        // keep two trailing spaces visible to the hard break check, which reads the raw line
        return line.stripTrailing();
    }

    private static void flushParagraph(List<Block> blocks, StringBuilder paragraph, int quote) {
        if (paragraph == null) return;
        String text = paragraph.toString().strip();
        if (!text.isEmpty()) blocks.add(new Paragraph(inline(text), quote));
    }

    private static void flushItem(List<Block> blocks, StringBuilder item, int depth, int number, int quote) {
        if (item == null) return;
        blocks.add(new Item(depth, number, inline(item.toString().strip()), quote));
    }

    // --- inline ---

    private record Look(boolean bold, boolean italic, boolean strike, String link) {
        Look with(char marker, int count) {
            if (marker == '~') return new Look(bold, italic, !strike, link);
            if (count >= 3) return new Look(!bold, !italic, strike, link);
            if (count == 2) return new Look(!bold, italic, strike, link);
            return new Look(bold, !italic, strike, link);
        }

        Look link(String url) {
            return new Look(bold, italic, strike, url);
        }
    }

    private static final Look PLAIN = new Look(false, false, false, null);
    private static final Pattern BARE_URL = Pattern.compile("https?://[^\\s<>()\\[\\]]*[^\\s<>()\\[\\].,;:!?'\"*_~]");

    public static List<Run> inline(String text) {
        List<Run> out = new ArrayList<>();
        inline(text, PLAIN, out);
        return merge(out);
    }

    private static void inline(String text, Look look, List<Run> out) {
        StringBuilder plain = new StringBuilder();
        int i = 0, n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            // escapes
            if (c == '\\' && i + 1 < n && "\\`*_{}[]()#+-.!~>|<".indexOf(text.charAt(i + 1)) >= 0) {
                plain.append(text.charAt(i + 1));
                i += 2;
                continue;
            }
            if (c == '\n') {
                flush(plain, look, out);
                out.add(new Run("\n", look));
                i++;
                continue;
            }
            // `code`
            if (c == '`') {
                int ticks = count(text, i, '`');
                int end = text.indexOf("`".repeat(ticks), i + ticks);
                if (end > 0) {
                    flush(plain, look, out);
                    String code = text.substring(i + ticks, end);
                    if (code.length() > 1 && code.startsWith(" ") && code.endsWith(" ")) code = code.substring(1, code.length() - 1);
                    out.add(new Run(code, look.bold, look.italic, look.strike, true, look.link, -1));
                    i = end + ticks;
                    continue;
                }
            }
            // [text](url) and inline images ![alt](url), the text may hold brackets of its own
            if (c == '[' || (c == '!' && i + 1 < n && text.charAt(i + 1) == '[')) {
                boolean picture = c == '!';
                int open = picture ? i + 1 : i;
                int close = matching(text, open);
                if (close > 0 && close + 1 < n && text.charAt(close + 1) == '(') {
                    int end = text.indexOf(')', close + 2);
                    if (end > 0) {
                        String label = text.substring(open + 1, close);
                        String url = text.substring(close + 2, end).trim();
                        int space = url.indexOf(' ');
                        if (space > 0) url = url.substring(0, space);
                        if (url.startsWith("<") && url.endsWith(">")) url = url.substring(1, url.length() - 1);
                        flush(plain, look, out);
                        if (picture) {
                            // an image inside a sentence: its alt text as a link to it
                            out.add(new Run(label.isEmpty() ? "image" : label, look.link(url)));
                        } else inline(label, look.link(url), out);
                        i = end + 1;
                        continue;
                    }
                }
            }
            // <https://...>
            if (c == '<') {
                int end = text.indexOf('>', i);
                if (end > 0) {
                    String inside = text.substring(i + 1, end);
                    if (inside.matches("https?://\\S+")) {
                        flush(plain, look, out);
                        out.add(new Run(inside, look.link(inside)));
                        i = end + 1;
                        continue;
                    }
                    if (inside.matches("/?(br|b|i|u|s|strong|em|del|p|/p)\\s*/?")) {
                        // simple html tags: a break, or ignored
                        if (inside.startsWith("br")) {
                            flush(plain, look, out);
                            out.add(new Run("\n", look));
                        }
                        i = end + 1;
                        continue;
                    }
                }
            }
            // bare URLs
            if ((c == 'h' || c == 'H') && look.link == null && (i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1)))) {
                Matcher url = BARE_URL.matcher(text).region(i, n);
                if (url.lookingAt()) {
                    flush(plain, look, out);
                    out.add(new Run(url.group(), look.link(url.group())));
                    i = url.end();
                    continue;
                }
            }
            // emphasis: * _ ~~
            if (c == '*' || c == '_' || (c == '~' && i + 1 < n && text.charAt(i + 1) == '~')) {
                int count = c == '~' ? 2 : Math.min(count(text, i, c), 3);
                String marker = String.valueOf(c).repeat(count);
                boolean opens = i + count < n && !Character.isWhitespace(text.charAt(i + count));
                // underscores inside words (snake_case) are text
                if (c == '_' && i > 0 && Character.isLetterOrDigit(text.charAt(i - 1))) opens = false;
                int close = opens ? closing(text, i + count, marker, c) : -1;
                if (close > 0) {
                    flush(plain, look, out);
                    inline(text.substring(i + count, close), look.with(c, count), out);
                    i = close + count;
                    continue;
                }
            }
            // colored circle emoji
            int cp = text.codePointAt(i);
            int dot = dotColor(cp);
            if (dot >= 0) {
                flush(plain, look, out);
                out.add(new Run("●", look.bold, look.italic, false, false, look.link, dot));
                i += Character.charCount(cp);
                if (i < n && text.charAt(i) == '️') i++;
                continue;
            }
            if (cp == 0xFE0F || cp == 0x200D) {
                i += Character.charCount(cp);
                continue;
            }
            plain.appendCodePoint(cp);
            i += Character.charCount(cp);
        }
        flush(plain, look, out);
    }

    /** The bracket that closes the one at {@code open}, or -1. */
    private static int matching(String text, int open) {
        int depth = 0;
        for (int j = open; j < text.length(); j++) {
            char c = text.charAt(j);
            if (c == '\\') {
                j++;
                continue;
            }
            if (c == '[') depth++;
            else if (c == ']' && --depth == 0) return j;
        }
        return -1;
    }

    /** Where {@code marker} closes emphasis opened before {@code from}, or -1. */
    private static int closing(String text, int from, String marker, char c) {
        int j = from;
        while (true) {
            int at = text.indexOf(marker, j);
            if (at < 0) return -1;
            boolean afterText = at > from && !Character.isWhitespace(text.charAt(at - 1));
            int after = at + marker.length();
            // "**bold***" or "_x_y": skip marks that belong to a longer run or sit inside a word
            boolean longer = after < text.length() && text.charAt(after) == c && marker.length() < 3 && c != '~';
            boolean wordAfter = c == '_' && after < text.length() && Character.isLetterOrDigit(text.charAt(after));
            if (afterText && !longer && !wordAfter) return at;
            j = at + 1;
        }
    }

    private static int count(String text, int at, char c) {
        int n = 0;
        while (at + n < text.length() && text.charAt(at + n) == c) n++;
        return n;
    }

    private static void flush(StringBuilder plain, Look look, List<Run> out) {
        if (plain.isEmpty()) return;
        out.add(new Run(plain.toString(), look));
        plain.setLength(0);
    }

    /** Neighbouring runs that look the same become one. */
    private static List<Run> merge(List<Run> runs) {
        List<Run> out = new ArrayList<>();
        for (Run run : runs) {
            if (!out.isEmpty()) {
                Run last = out.get(out.size() - 1);
                if (!run.isDot() && !last.isDot() && !run.text().equals("\n") && !last.text().equals("\n")
                    && last.bold() == run.bold() && last.italic() == run.italic() && last.strike() == run.strike()
                    && last.code() == run.code() && java.util.Objects.equals(last.link(), run.link())) {
                    out.set(out.size() - 1, new Run(last.text() + run.text(), last.bold(), last.italic(), last.strike(), last.code(), last.link(), -1));
                    continue;
                }
            }
            out.add(run);
        }
        return out;
    }

    /** The color of a circle emoji as the game can't draw them, or -1. */
    static int dotColor(int codePoint) {
        return switch (codePoint) {
            case 0x1F7E2 -> 0x55C254; // green
            case 0x1F534 -> 0xE5484D; // red
            case 0x1F535 -> 0x4C8DF6; // blue
            case 0x1F7E1 -> 0xF2C94C; // yellow
            case 0x1F7E0 -> 0xF2994A; // orange
            case 0x1F7E3 -> 0xA472E8; // purple
            case 0x1F7E4 -> 0x9A6A44; // brown
            case 0x26AB -> 0x3A3A3A;  // black
            case 0x26AA -> 0xEDEDED;  // white
            default -> -1;
        };
    }
}
