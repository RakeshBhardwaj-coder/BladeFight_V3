package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerName: String,
    val score: Int,
    val kills: Int,
    val survivalSeconds: Int,
    val accountLevel: Int,
    val isLocalPlayer: Boolean = true,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val amount: Int,
    val balanceAfter: Int,
    val xpAwarded: Int,
    val itemKey: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)
