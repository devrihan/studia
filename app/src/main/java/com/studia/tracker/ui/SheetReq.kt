package com.studia.tracker.ui

import com.studia.tracker.data.Slot
import com.studia.tracker.data.Subject
import java.time.LocalDate

/** Which bottom sheet is open. */
sealed interface SheetReq {
    data class AddSlot(val day: Int) : SheetReq
    data class EditSlot(val slot: Slot) : SheetReq
    data class Options(val slot: Slot, val date: LocalDate) : SheetReq
    data class OtherTime(val slot: Slot, val date: LocalDate) : SheetReq
    data class Unavailable(val slot: Slot, val date: LocalDate) : SheetReq
    data class EditSubject(val subject: Subject?) : SheetReq
}
