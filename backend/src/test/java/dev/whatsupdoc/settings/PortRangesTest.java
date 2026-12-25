package dev.whatsupdoc.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PortRangesTest {

    @Test
    void numbersAndRangesBecomeASortedSetOfPorts() {
        // given
        List<String> entries = List.of("8000-8002", "22", "8001");

        // when
        List<Integer> ports = PortRanges.parse(entries);

        // then
        assertThat(ports).containsExactly(22, 8000, 8001, 8002);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "65536", "10-1", "ssh", "1-2000", ""})
    void anImpossibleEntryIsRejected(String entry) {
        // given
        List<String> entries = List.of(entry);

        // then
        assertThatThrownBy(() -> PortRanges.parse(entries)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void consecutivePortsAreWrittenAsARange() {
        // when
        String text = PortRanges.format(List.of(22, 8000, 8001, 8002, 9000));

        // then
        assertThat(text).isEqualTo("22, 8000-8002, 9000");
    }
}
