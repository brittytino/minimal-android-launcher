package de.brittytino.android.launcher.data

import androidx.annotation.StringRes
import de.brittytino.android.launcher.R

/** What a focus session is for. Not everybody sits at a desk all day. */
enum class FocusKind(@param:StringRes val label: Int, @param:StringRes val line: Int, val minutes: Int) {
    WORK(R.string.focus_kind_work, R.string.focus_kind_work_line, 45),
    STUDY(R.string.focus_kind_study, R.string.focus_kind_study_line, 25),
    READ(R.string.focus_kind_read, R.string.focus_kind_read_line, 25),
    FAMILY(R.string.focus_kind_family, R.string.focus_kind_family_line, 60),
    MOVE(R.string.focus_kind_move, R.string.focus_kind_move_line, 45),
    REST(R.string.focus_kind_rest, R.string.focus_kind_rest_line, 15)
}
