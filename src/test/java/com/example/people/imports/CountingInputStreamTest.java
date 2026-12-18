package com.example.people.imports;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class CountingInputStreamTest {

    @Test
    void countsBytesReadOneByOneInBlocksAndSkipped() throws IOException {
        try (CountingInputStream in = new CountingInputStream(new ByteArrayInputStream(new byte[100]))) {
            in.read();
            assertThat(in.getCount()).isEqualTo(1);

            assertThat(in.read(new byte[30], 0, 30)).isEqualTo(30);
            assertThat(in.getCount()).isEqualTo(31);

            assertThat(in.skip(19)).isEqualTo(19);
            assertThat(in.getCount()).isEqualTo(50);

            assertThat(in.readAllBytes()).hasSize(50);
            assertThat(in.getCount()).isEqualTo(100);
        }
    }

    @Test
    void doesNotCountTheEndOfTheStream() throws IOException {
        try (CountingInputStream in = new CountingInputStream(new ByteArrayInputStream(new byte[2]))) {
            in.readAllBytes();

            assertThat(in.read()).isEqualTo(-1);
            assertThat(in.read(new byte[10], 0, 10)).isEqualTo(-1);
            assertThat(in.getCount()).isEqualTo(2);
        }
    }
}
