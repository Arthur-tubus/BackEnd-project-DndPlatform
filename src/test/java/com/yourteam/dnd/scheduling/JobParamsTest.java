package com.yourteam.dnd.scheduling;

import org.junit.jupiter.api.Test;
import org.quartz.JobDataMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobParamsTest {

    private static JobDataMap mapOf(String key, Object value) {
        JobDataMap map = new JobDataMap();
        map.put(key, value);
        return map;
    }

    @Test
    void requireString_keyPresent_returnsValue() {
        assertThat(JobParams.requireString(mapOf("reportType", "DAILY"), "reportType")).isEqualTo("DAILY");
    }

    @Test
    void requireString_keyMissing_throwsExplicitErrorNamingTheKey() {
        assertThatThrownBy(() -> JobParams.requireString(new JobDataMap(), "reportType"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reportType");
    }

    @Test
    void requireInt_integerValue_returnsIt() {
        assertThat(JobParams.requireInt(mapOf("windowDays", 7), "windowDays")).isEqualTo(7);
    }

    @Test
    void requireInt_numericTextWithSpaces_isParsed() {
        assertThat(JobParams.requireInt(mapOf("windowDays", " 7 "), "windowDays")).isEqualTo(7);
    }

    @Test
    void requireInt_keyMisspelled_throwsExplicitErrorNamingTheExpectedKey() {
        assertThatThrownBy(() -> JobParams.requireInt(mapOf("windowDay", 7), "windowDays"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("windowDays");
    }

    @Test
    void requireInt_notANumber_throwsExplicitErrorWithKeyAndValue() {
        assertThatThrownBy(() -> JobParams.requireInt(mapOf("windowDays", "abc"), "windowDays"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("windowDays")
                .hasMessageContaining("abc");
    }

    @Test
    void requireBoolean_booleanAndTextValues_areAccepted() {
        assertThat(JobParams.requireBoolean(mapOf("flag", true), "flag")).isTrue();
        assertThat(JobParams.requireBoolean(mapOf("flag", "TRUE"), "flag")).isTrue();
        assertThat(JobParams.requireBoolean(mapOf("flag", "false"), "flag")).isFalse();
    }

    @Test
    void requireBoolean_unknownText_throwsExplicitError() {
        assertThatThrownBy(() -> JobParams.requireBoolean(mapOf("flag", "yes"), "flag"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("flag")
                .hasMessageContaining("yes");
    }

    @Test
    void requireBoolean_keyMissing_throwsExplicitErrorNamingTheKey() {
        assertThatThrownBy(() -> JobParams.requireBoolean(new JobDataMap(), "flag"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("flag");
    }
}
