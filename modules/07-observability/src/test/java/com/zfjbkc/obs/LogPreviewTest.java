package com.zfjbkc.obs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LogPreviewTest {

    @Test
    void preview_null_returnsNull() {
        assertNull(LogPreview.preview(null, 32));
    }

    @Test
    void preview_shortText_returnsUnchanged() {
        assertEquals("hello", LogPreview.preview("hello", 32));
    }

    @Test
    void preview_longText_truncatesWithEllipsis() {
        String text = "abcdefghijklmnopqrstuvwxyz0123456789";
        assertEquals("abcdefghijklmnopqrstuvwxyz012345…", LogPreview.preview(text, 32));
    }
}
