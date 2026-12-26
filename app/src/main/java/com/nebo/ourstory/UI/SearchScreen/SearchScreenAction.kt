package com.nebo.ourstory.UI.SearchScreen

sealed interface SearchScreenAction {
    data class Search(val query: String) : SearchScreenAction
    data object Close : SearchScreenAction
}
