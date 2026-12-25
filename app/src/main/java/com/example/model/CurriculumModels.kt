package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class BookInfo(
    val id: String,
    val nameHindi: String,
    val nameEnglish: String = "",
) {
    val displayTitle: String
        get() = if (nameEnglish.isNotBlank()) "$nameHindi ($nameEnglish)" else nameHindi
}

@Immutable
data class SubjectInfo(
    val id: String,
    val nameHindi: String,
    val subtitleHindi: String,
    val accentIndex: Int,
    val books: List<BookInfo> = emptyList(),
) {
    val hasBooks: Boolean get() = books.isNotEmpty()
}

object WhatStudyCurriculum {

    val juniorClasses: List<Int> = listOf(6, 7, 8, 9, 10)
    val seniorClasses: List<Int> = listOf(11, 12)
    val allClasses: List<Int> = juniorClasses + seniorClasses

    // कक्षा 6 से 10 (6 Subjects)
    val juniorSubjects: List<SubjectInfo> = listOf(
        SubjectInfo(
            id = "hindi",
            nameHindi = "हिंदी",
            subtitleHindi = "गद्य, पद्य एवं व्याकरण",
            accentIndex = 0,
        ),
        SubjectInfo(
            id = "english",
            nameHindi = "अंग्रेज़ी",
            subtitleHindi = "रीडर एवं ग्रामर",
            accentIndex = 1,
        ),
        SubjectInfo(
            id = "maths",
            nameHindi = "गणित",
            subtitleHindi = "सूत्र, उदाहरण एवं अभ्यास",
            accentIndex = 2,
        ),
        SubjectInfo(
            id = "science",
            nameHindi = "विज्ञान",
            subtitleHindi = "भौतिक, रसायन एवं जीव",
            accentIndex = 3,
        ),
        SubjectInfo(
            id = "social_science",
            nameHindi = "सामाजिक विज्ञान",
            subtitleHindi = "इतिहास, भूगोल, नागरिकशास्त्र",
            accentIndex = 4,
        ),
        SubjectInfo(
            id = "sanskrit",
            nameHindi = "संस्कृत",
            subtitleHindi = "पाठ, अनुवाद एवं व्याकरण",
            accentIndex = 5,
        ),
    )

    // कक्षा 11 व 12 आर्ट्स (Book-wise structure; English NOT included)
    val seniorArtsSubjects: List<SubjectInfo> = listOf(
        SubjectInfo(
            id = "hindi_sahitya",
            nameHindi = "हिंदी साहित्य",
            subtitleHindi = "2 किताबें: अंतरा, अंतराल",
            accentIndex = 0,
            books = listOf(
                BookInfo(id = "antra", nameHindi = "अंतरा", nameEnglish = "Antra"),
                BookInfo(id = "antaral", nameHindi = "अंतराल", nameEnglish = "Antaral"),
            ),
        ),
        SubjectInfo(
            id = "hindi_anivarya",
            nameHindi = "हिंदी अनिवार्य",
            subtitleHindi = "2 किताबें: आरोह, वितान",
            accentIndex = 5,
            books = listOf(
                BookInfo(id = "aaroh", nameHindi = "आरोह", nameEnglish = "Aaroh"),
                BookInfo(id = "vitan", nameHindi = "वितान", nameEnglish = "Vitan"),
            ),
        ),
        SubjectInfo(
            id = "geography",
            nameHindi = "भूगोल",
            subtitleHindi = "3 किताबें: पुस्तक 1, 2, 3",
            accentIndex = 3,
            books = listOf(
                BookInfo(id = "book_1", nameHindi = "पुस्तक 1", nameEnglish = "Book 1"),
                BookInfo(id = "book_2", nameHindi = "पुस्तक 2", nameEnglish = "Book 2"),
                BookInfo(id = "book_3", nameHindi = "पुस्तक 3", nameEnglish = "Book 3"),
            ),
        ),
        SubjectInfo(
            id = "political_science",
            nameHindi = "राजनीति विज्ञान",
            subtitleHindi = "2 किताबें: पुस्तक 1, 2",
            accentIndex = 2,
            books = listOf(
                BookInfo(id = "book_1", nameHindi = "पुस्तक 1", nameEnglish = "Book 1"),
                BookInfo(id = "book_2", nameHindi = "पुस्तक 2", nameEnglish = "Book 2"),
            ),
        ),
    )

    fun subjectsForClass(classLevel: Int): List<SubjectInfo> =
        if (classLevel <= 10) juniorSubjects else seniorArtsSubjects

    fun findSubject(classLevel: Int, subjectId: String): SubjectInfo? =
        subjectsForClass(classLevel).firstOrNull { it.id == subjectId }
            ?: (juniorSubjects + seniorArtsSubjects).firstOrNull { it.id == subjectId }

    fun findBook(classLevel: Int, subjectId: String, bookId: String): BookInfo? =
        findSubject(classLevel, subjectId)?.books?.firstOrNull { it.id == bookId }

    fun classLabel(classLevel: Int): String =
        if (classLevel >= 11) "कक्षा $classLevel (आर्ट्स)" else "कक्षा $classLevel"
}
