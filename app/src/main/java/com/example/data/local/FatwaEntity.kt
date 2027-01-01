package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fatwas")
data class FatwaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val question: String,
    val categoryLabel: String,
    val referenceContext: String?,
    val answerMode: String,
    val title: String,
    val rulingSummary: String,
    val rulingStrengthLabel: String,
    val evidenceAndUsul: String,
    val detailedExplanation: String,
    val internalKhilaf: String,
    val citationsJson: String,
    val disclaimer: String,
    val followUpQuestionsJson: String,
    val isFavorite: Boolean,
    val createdAt: Long,
)
