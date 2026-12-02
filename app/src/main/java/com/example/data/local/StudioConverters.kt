package com.example.data.local

import androidx.room.TypeConverter

class StudioConverters {
  @TypeConverter
  fun fromPracticeStatus(status: PracticeStatus): String = status.name

  @TypeConverter
  fun toPracticeStatus(value: String): PracticeStatus =
    runCatching { PracticeStatus.valueOf(value) }.getOrDefault(PracticeStatus.NOT_STARTED)
}
