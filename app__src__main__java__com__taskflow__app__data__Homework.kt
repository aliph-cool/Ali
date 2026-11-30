package com.taskflow.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One homework assignment, stored in the "homework" table. */
@Entity(tableName = "homework")
data class Homework(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val title: String,
    val description: String = "",
    /** Deadline as epoch milliseconds (UTC). */
    val deadline: Long,
    val priority: Int = Priority.MEDIUM,
    val completed: Boolean = false,
    val completedAt: Long? = null
)

object Priority {
    const val LOW = 0
    const val MEDIUM = 1
    const val HIGH = 2
}
