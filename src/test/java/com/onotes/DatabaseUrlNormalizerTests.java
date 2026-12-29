package com.onotes;

import com.onotes.config.DatabaseUrlNormalizer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseUrlNormalizerTests {

    @Test
    void parsesPostgresUrlWithDefaultPortAndQuery() {
        var result = DatabaseUrlNormalizer.parse(
                "postgres://alice:p%40ss%3Aw0rd@ep-cool.neon.tech/onotes?sslmode=require"
        );

        assertThat(result).isPresent();
        assertThat(result.get().url()).isEqualTo("jdbc:postgresql://ep-cool.neon.tech:5432/onotes?sslmode=require");
        assertThat(result.get().username()).isEqualTo("alice");
        assertThat(result.get().password()).isEqualTo("p@ss:w0rd");
    }

    @Test
    void parsesPostgresqlUrlWithCustomPort() {
        var result = DatabaseUrlNormalizer.parse(
                "postgresql://user:secret@db.internal:5433/mydb"
        );

        assertThat(result).isPresent();
        assertThat(result.get().url()).isEqualTo("jdbc:postgresql://db.internal:5433/mydb");
        assertThat(result.get().username()).isEqualTo("user");
        assertThat(result.get().password()).isEqualTo("secret");
    }

    @Test
    void passesThroughJdbcUrl() {
        var result = DatabaseUrlNormalizer.parse("jdbc:postgresql://localhost:5432/onotes");
        assertThat(result).isPresent();
        assertThat(result.get().url()).isEqualTo("jdbc:postgresql://localhost:5432/onotes");
        assertThat(result.get().username()).isNull();
        assertThat(result.get().password()).isNull();
    }

    @Test
    void returnsEmptyForBlankOrUnsupportedScheme() {
        assertThat(DatabaseUrlNormalizer.parse(null)).isEmpty();
        assertThat(DatabaseUrlNormalizer.parse("   ")).isEmpty();
        assertThat(DatabaseUrlNormalizer.parse("mysql://user:pass@host/db")).isEmpty();
    }

    @Test
    void rejectsPostgresUrlWithoutHost() {
        assertThatThrownBy(() -> DatabaseUrlNormalizer.parse("postgres:///onotes"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
