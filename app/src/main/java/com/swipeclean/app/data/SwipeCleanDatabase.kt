package com.swipeclean.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter
    fun fromMediaKind(value: MediaKind): String = value.name

    @TypeConverter
    fun toMediaKind(value: String): MediaKind = MediaKind.valueOf(value)

    @TypeConverter
    fun fromItemState(value: ItemState): String = value.name

    @TypeConverter
    fun toItemState(value: String): ItemState = ItemState.valueOf(value)

    @TypeConverter
    fun fromSortOrder(value: SortOrder): String = value.name

    @TypeConverter
    fun toSortOrder(value: String): SortOrder = SortOrder.valueOf(value)
}

@Database(
    entities = [MediaItemEntity::class, ActionLogEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class SwipeCleanDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao

    companion object {
        fun build(context: Context): SwipeCleanDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SwipeCleanDatabase::class.java,
                "swipeclean.db",
            ).build()
        }
    }
}
