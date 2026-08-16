package com.zfjbkc.structured.validate;

import com.zfjbkc.structured.eval.TicketSamples;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TicketSamplesTest {

    @Test
    void loadClasspath_hasTwentyIoPairs() {
        List<TicketSamples.Sample> samples = TicketSamples.loadClasspath();
        assertEquals(20, samples.size());
        assertFalse(samples.get(0).text().isBlank());
        assertFalse(samples.get(0).expectedCategory().isBlank());
    }
}
