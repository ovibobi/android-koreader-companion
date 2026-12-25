package io.github.woxakv.koreadercompanion.data.local.db

import io.github.woxakv.koreadercompanion.domain.model.ReadingProgress

data class BookStatsDto(
    val id: Long,
    val title: String,
    val authors: String?,
    val lastOpen: Long,
    val pages: Int,
    val totalReadTime: Long,
    val totalReadPages: Int,
)

fun BookStatsDto.toReadingProgress(
    currentPage: Int,
    totalPages: Int = pages,
): ReadingProgress = ReadingProgress(
    currentPage = currentPage,
    totalPages = totalPages,
    totalReadTimeSeconds = totalReadTime,
    totalReadPages = totalReadPages,
)
