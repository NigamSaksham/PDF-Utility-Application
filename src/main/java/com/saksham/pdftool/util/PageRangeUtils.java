package com.saksham.pdftool.util;

import java.util.*;

/**
 * Utility methods for parsing and manipulating PDF page-range specifications.
 *
 * <p>Accepted human-readable format: comma-separated tokens where each token is either
 * a single page number (e.g. {@code 5}) or a range (e.g. {@code 1-3} or {@code 7-end}).
 * Spaces around commas and dashes are ignored.
 */
public final class PageRangeUtils {

    private PageRangeUtils() {}

    /**
     * Parse a human-readable page-range spec into a sorted set of 1-based page numbers.
     *
     * @param spec       e.g. {@code "1-3, 5, 7-9"}
     * @param totalPages total number of pages in the document (used to resolve {@code "end"})
     * @return sorted set of matched page numbers (may be empty)
     */
    public static SortedSet<Integer> parseRangeSpec(String spec, int totalPages) {
        SortedSet<Integer> pages = new TreeSet<>();
        if (spec == null || spec.trim().isEmpty()) return pages;

        for (String part : spec.split(",")) {
            part = part.trim();
            if (part.isEmpty()) continue;

            if (part.contains("-")) {
                String[] bounds = part.split("-", 2);
                int start = Integer.parseInt(bounds[0].trim());
                String endStr = bounds[1].trim();
                int end = endStr.equalsIgnoreCase("end") ? totalPages : Integer.parseInt(endStr);
                for (int i = Math.max(1, start); i <= Math.min(totalPages, end); i++) {
                    pages.add(i);
                }
            } else {
                int p = Integer.parseInt(part.trim());
                if (p >= 1 && p <= totalPages) pages.add(p);
            }
        }
        return pages;
    }

    /**
     * Validate a deletion page-range spec.
     *
     * @return {@code null} if valid; otherwise a human-readable error message
     */
    public static String validateDeleteSpec(String spec, int totalPages) {
        if (spec == null || spec.trim().isEmpty()) {
            return "Page range cannot be empty.";
        }
        try {
            SortedSet<Integer> pages = parseRangeSpec(spec, totalPages);
            if (pages.isEmpty()) {
                return "No valid pages found in the given range.";
            }
            if (pages.size() >= totalPages) {
                return "Cannot delete all pages – at least one page must remain.";
            }
            return null; // valid
        } catch (NumberFormatException e) {
            return "Invalid page range format. Use e.g. 1-3, 5, 7-9";
        }
    }

    /**
     * Given a set of pages to delete, compute the pdftk {@code cat} spec of pages to keep.
     *
     * <p>Example: {@code totalPages=10}, {@code deletePages={2,3,5}} → {@code "1 4 6-10"}
     */
    public static String computeKeptPagesSpec(SortedSet<Integer> deletePages, int totalPages) {
        List<Integer> kept = new ArrayList<>();
        for (int i = 1; i <= totalPages; i++) {
            if (!deletePages.contains(i)) kept.add(i);
        }
        return buildPdftKCatSpec(kept);
    }

    /**
     * Build a compact pdftk {@code cat} spec from an ordered list of page numbers.
     * Consecutive sequences are compressed into ranges; non-consecutive pages are listed individually.
     *
     * <p>Example: {@code [1, 2, 3, 5, 7, 8, 9]} → {@code "1-3 5 7-9"}
     *
     * @param pages ordered (not necessarily sorted) list of 1-based page numbers
     * @return space-separated pdftk page spec, or empty string if the list is empty
     */
    public static String buildPdftKCatSpec(List<Integer> pages) {
        if (pages.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        int start = pages.get(0);
        int prev = start;

        for (int i = 1; i < pages.size(); i++) {
            int curr = pages.get(i);
            if (curr == prev + 1) {
                prev = curr;
            } else {
                appendSegment(sb, start, prev);
                start = curr;
                prev = curr;
            }
        }
        appendSegment(sb, start, prev);

        return sb.toString().trim();
    }

    private static void appendSegment(StringBuilder sb, int start, int end) {
        if (sb.length() > 0) sb.append(' ');
        if (end > start) {
            sb.append(start).append('-').append(end);
        } else {
            sb.append(start);
        }
    }
}
