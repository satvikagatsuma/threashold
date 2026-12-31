package com.threshold.gatekeeper.data.db

import androidx.room.TypeConverter
import com.threshold.gatekeeper.domain.LoosenActionType
import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import com.threshold.gatekeeper.domain.VerdictType

class Converters {
    @TypeConverter
    fun fromStringList(list: List<String>): String = list.joinToString(separator = "||")

    @TypeConverter
    fun toStringList(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split("||").filter { it.isNotBlank() }

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(raw: String): ScheduleType =
        runCatching { ScheduleType.valueOf(raw) }.getOrDefault(ScheduleType.EVERY_DAY)

    @TypeConverter
    fun fromVerdictType(value: VerdictType): String = value.name

    @TypeConverter
    fun toVerdictType(raw: String): VerdictType =
        runCatching { VerdictType.valueOf(raw) }.getOrDefault(VerdictType.HOLD)

    @TypeConverter
    fun fromPersonality(value: Personality): String = value.name

    @TypeConverter
    fun toPersonality(raw: String): Personality =
        runCatching { Personality.valueOf(raw) }.getOrDefault(Personality.REFLECTIVE)

    @TypeConverter
    fun fromLoosenActionType(value: LoosenActionType): String = value.name

    @TypeConverter
    fun toLoosenActionType(raw: String): LoosenActionType =
        runCatching { LoosenActionType.valueOf(raw) }.getOrDefault(LoosenActionType.DELETE_RULE)

    @TypeConverter
    fun fromUnlockStatus(value: UnlockRequestStatus): String = value.name

    @TypeConverter
    fun toUnlockStatus(raw: String): UnlockRequestStatus =
        runCatching { UnlockRequestStatus.valueOf(raw) }.getOrDefault(UnlockRequestStatus.WAITING_COOLDOWN)
}
