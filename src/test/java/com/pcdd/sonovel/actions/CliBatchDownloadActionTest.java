package com.pcdd.sonovel.actions;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CliBatchDownloadActionTest {

    @Test
    void parseLines() {
        List<String> lines = List.of(
                "诡秘之主 爱潜水的乌贼",
                "",
                "# 这是注释",
                "惊悚乐园",
                "  秦吏   七月新番  "
        );

        List<CliBatchDownloadAction.BookLine> books = CliBatchDownloadAction.parseLines(lines);

        assertEquals(3, books.size());
        assertEquals("诡秘之主", books.get(0).bookName());
        assertEquals("爱潜水的乌贼", books.get(0).author());
        assertEquals(1, books.get(0).lineNo());
        assertEquals("惊悚乐园", books.get(1).bookName());
        assertEquals("", books.get(1).author());
        assertEquals("秦吏", books.get(2).bookName());
        assertEquals("七月新番", books.get(2).author());
        assertEquals(5, books.get(2).lineNo());
    }

}
