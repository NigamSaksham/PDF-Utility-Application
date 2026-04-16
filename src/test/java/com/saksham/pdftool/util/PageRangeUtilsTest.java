package com.saksham.pdftool.util;

import org.junit.jupiter.api.Test;

import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

class PageRangeUtilsTest {

    @Test
    void parseRangeSpecSupportsEndToken() {
        SortedSet<Integer> pages = PageRangeUtils.parseRangeSpec("2-4, 6-end", 8);
        assertEquals(new TreeSet<>(java.util.List.of(2, 3, 4, 6, 7, 8)), pages);
    }

    @Test
    void validateDeleteSpecRejectsDeletingAllPages() {
        String error = PageRangeUtils.validateDeleteSpec("1-end", 5);
        assertEquals("Cannot delete all pages – at least one page must remain.", error);
    }
}
