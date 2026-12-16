package com.coredumped.project.features.learning.time.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.coredumped.project.R

enum class TimePeriod(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    Morning(R.string.period_morning, R.drawable.morning),
    Afternoon(R.string.period_afternoon, R.drawable.afternoon),
    Evening(R.string.period_evening, R.drawable.evening),
    Night(R.string.period_night, R.drawable.night)
}

data class DailyRoutineItem(
    @StringRes val nameRes: Int,
    @DrawableRes val activityImageRes: Int,
    val period: TimePeriod,
    @DrawableRes val timeIconRes: Int,
    @StringRes val voiceoverRes: Int
)

object TimeLearningData {
    val items: List<DailyRoutineItem> = listOf(
        DailyRoutineItem(
            nameRes = R.string.routine_wake_up_name,
            activityImageRes = R.drawable.wake_up,
            period = TimePeriod.Morning,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_wake_up_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_brush_teeth_name,
            activityImageRes = R.drawable.brush_teeth,
            period = TimePeriod.Morning,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_brush_teeth_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_wear_id_name,
            activityImageRes = R.drawable.wear_id,
            period = TimePeriod.Morning,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_wear_id_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_go_to_school_name,
            activityImageRes = R.drawable.go_to_school,
            period = TimePeriod.Morning,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_go_to_school_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_eat_lunch_name,
            activityImageRes = R.drawable.eat_lunch,
            period = TimePeriod.Afternoon,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_eat_lunch_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_play_name,
            activityImageRes = R.drawable.play,
            period = TimePeriod.Evening,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_play_desc
        ),
        DailyRoutineItem(
            nameRes = R.string.routine_sleep_name,
            activityImageRes = R.drawable.sleep,
            period = TimePeriod.Night,
            timeIconRes = R.drawable.clock_icon,
            voiceoverRes = R.string.routine_sleep_desc
        )
    )
}
