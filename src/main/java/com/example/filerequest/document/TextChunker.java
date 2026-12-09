package com.example.filerequest.document;
import java.util.ArrayList;
import java.util.List;
/** Splits text into overlapping chunks, preferring to cut at paragraph or sentence ends. */
final class TextChunker {
    private TextChunker() {}
    static List<String> split(String text, int size, int overlap) {
        if (size <= overlap) throw new IllegalArgumentException("chunk size must exceed overlap");
        String t = text.strip();
        List<String> out = new ArrayList<>();
        int start = 0;
        while (start < t.length()) {
            int end = Math.min(start + size, t.length());
            if (end < t.length()) {
                int cut = Math.max(t.lastIndexOf("\n\n", end), t.lastIndexOf(". ", end));
                if (cut > start + size / 2) end = cut + 1;
            }
            String piece = t.substring(start, end).strip();
            if (!piece.isEmpty()) out.add(piece);
            if (end >= t.length()) break;
            start = Math.max(end - overlap, start + 1);
        }
        return out;
    }
}
