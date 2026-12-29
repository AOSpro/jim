package com.aospro.jim.buffer;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GapBufferTest {
    @Test
    void randomEditsMatchAReferenceString() {
        GapBuffer buffer = new GapBuffer();
        StringBuilder expected = new StringBuilder();
        Random random = new Random(1234);

        for (int step = 0; step < 1_000; step++) {
            if (expected.isEmpty() || random.nextBoolean()) {
                int index = random.nextInt(expected.length() + 1);
                char character = (char) ('a' + random.nextInt(26));
                expected.insert(index, character);
                buffer.insert(index, character);
            } else {
                int start = random.nextInt(expected.length());
                int end = start + random.nextInt(expected.length() - start + 1);
                expected.delete(start, end);
                buffer.delete(start, end);
            }

            assertEquals(expected.length(), buffer.length());
            assertEquals(expected.toString(), buffer.substring(0, buffer.length()));
        }
    }
}
