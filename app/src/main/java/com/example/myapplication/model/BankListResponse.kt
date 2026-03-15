package com.example.myapplication.model

data class BankListResponse(
    val code: Int,
    val msg: String?,
    val data: List<BankNode>?
)

data class BankNode(
    val id: Int,
    val name: String
)