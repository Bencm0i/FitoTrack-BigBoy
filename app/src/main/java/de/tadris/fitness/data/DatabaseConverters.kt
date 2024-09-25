package de.tadris.fitness.data

import androidx.room.TypeConverter

class DatabaseConverters {
    @TypeConverter
    fun fromStringArray(array: ArrayList<String>?): String? {
        return array?.joinToString(",") { it.replace(",", "\\,") }
    }

    @TypeConverter
    fun toStringArray(value: String?): ArrayList<String> {
        if (value.isNullOrEmpty()) {
            return ArrayList(emptyList<String>())
        }
        return ArrayList(value.split("(?<!\\\\),".toRegex()))
    }
}
