package de.mohit.locmock.core.common.serializers

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.time.format.DateTimeParseException

class LocalDateSerializerTest {

    private val encoderMock = mockk<Encoder>(relaxed = true)
    private val decoderMock = mockk<Decoder>()

    private lateinit var sut: LocalDateSerializer

    @BeforeEach
    fun setup() {
        sut = LocalDateSerializer
    }

    @Test
    fun `descriptor has LocalDate class name as serial name`() {
        // Prepare
        // Act
        val result = sut.descriptor.serialName

        // Assert
        assertEquals(LocalDate::class.java.name, result)
    }

    @Test
    fun `descriptor kind is STRING`() {
        // Prepare
        // Act
        val result = sut.descriptor.kind

        // Assert
        assertEquals(PrimitiveKind.STRING, result)
    }

    @ParameterizedTest
    @CsvSource(
        "2024-03-15, 2024, 3, 15",
        "2024-01-01, 2024, 1, 1",
        "2024-12-31, 2024, 12, 31",
        "2024-02-29, 2024, 2, 29",
    )
    fun `serialize encodes LocalDate as ISO-8601 string`(expected: String, year: Int, month: Int, day: Int) {
        // Prepare
        val date = LocalDate.of(year, month, day)

        // Act
        sut.serialize(encoderMock, date)

        // Assert
        verify(exactly = 1) { encoderMock.encodeString(expected) }
    }

    @ParameterizedTest
    @CsvSource(
        "2024-03-15, 2024, 3, 15",
        "2024-02-29, 2024, 2, 29",
    )
    fun `deserialize decodes ISO-8601 string to LocalDate`(input: String, year: Int, month: Int, day: Int) {
        // Prepare
        every { decoderMock.decodeString() } returns input

        // Act
        val result = sut.deserialize(decoderMock)

        // Assert
        assertEquals(LocalDate.of(year, month, day), result)
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-date", "", "2023-02-29", "15.03.2024"])
    fun `deserialize throws DateTimeParseException for invalid date string`(input: String) {
        // Prepare
        every { decoderMock.decodeString() } returns input

        // Act
        // Assert
        assertThrows<DateTimeParseException> {
            sut.deserialize(decoderMock)
        }
    }

    @Test
    fun `encoding and decoding with Json preserves LocalDate`() {
        // Prepare
        val original = LocalDate.of(2024, 2, 29)

        // Act
        val encoded = Json.encodeToString(sut, original)
        val result = Json.decodeFromString(sut, encoded)

        // Assert
        assertEquals("\"2024-02-29\"", encoded)
        assertEquals(original, result)
    }
}