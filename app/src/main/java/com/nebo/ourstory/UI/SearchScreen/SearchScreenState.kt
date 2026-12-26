package com.nebo.ourstory.UI.SearchScreen

import com.nebo.ourstory.Models.NoteFilter

data class SearchScreenState(
    val query: String = "",
    val filter: NoteFilter.Ranked = NoteFilter.Ranked(emptyList()),
    val notFound: Boolean = false
)
