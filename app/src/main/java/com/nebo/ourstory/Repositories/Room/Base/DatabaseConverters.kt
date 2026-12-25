package com.nebo.ourstory.Repositories.Room.Base

import androidx.room.TypeConverter
import java.nio.ByteBuffer
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID

class DatabaseConverters {
    @TypeConverter
    fun encodeUUID(id: UUID): ByteArray = ByteBuffer.allocate(16)
        .putLong(id.mostSignificantBits).putLong(id.leastSignificantBits).array()

    @TypeConverter
    fun decodeUUID(bytes: ByteArray): UUID {
        require(bytes.size == 16) { "Expected a 16-byte UUID" }
        return ByteBuffer.wrap(bytes).run { UUID(long, long) }
    }

    @TypeConverter
    fun encodeDate(date: Instant): String = grdbDate.format(date)

    @TypeConverter
    fun decodeDate(text: String): Instant =
        LocalDateTime.parse(text, grdbDate).toInstant(ZoneOffset.UTC)

    private companion object {
        val grdbDate: DateTimeFormatter =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss.SSS", Locale.ROOT)
                .withResolverStyle(ResolverStyle.STRICT)
                .withZone(ZoneOffset.UTC)
    }
}
