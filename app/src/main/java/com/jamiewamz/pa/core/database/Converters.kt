package com.jamiewamz.pa.core.database

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun notificationSourceToString(value: NotificationSource): String = value.name

    @TypeConverter
    fun stringToNotificationSource(value: String): NotificationSource =
        enumValueOf<NotificationSource>(value)

    @TypeConverter
    fun directionToString(value: TransactionDirection): String = value.name

    @TypeConverter
    fun stringToDirection(value: String): TransactionDirection =
        enumValueOf<TransactionDirection>(value)

    @TypeConverter
    fun insightKindToString(value: InsightKind): String = value.name

    @TypeConverter
    fun stringToInsightKind(value: String): InsightKind = enumValueOf<InsightKind>(value)
}

