package com.example.apptodo_list.data

import java.io.Serializable

data class Group(
    val id: String = "",
    val name: String = "",
    val leaderId: String = "",
    val leaderName: String = "",
    val members: List<String> = emptyList(),
    val memberEmails: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String = "" // đồng bộ phân quyền
) : Serializable