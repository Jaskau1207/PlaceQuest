package com.placequest.app.data

import kotlin.math.sqrt

object Levels {
    private val titles = listOf("Rookie", "Apprentice", "Coder", "Hacker", "Architect", "Wizard", "Legend")

    fun levelFor(xp: Int): Int = sqrt(xp / 50.0).toInt() + 1
    fun startXp(level: Int): Int = 50 * (level - 1) * (level - 1)
    fun title(level: Int): String = titles[minOf(level - 1, titles.lastIndex)]
    fun toNext(xp: Int): Int = startXp(levelFor(xp) + 1) - xp
    fun progress(xp: Int): Float {
        val l = levelFor(xp)
        val s = startXp(l)
        return (xp - s) / (startXp(l + 1) - s).toFloat()
    }
}

data class Badge(val emoji: String, val title: String, val desc: String, val unlocked: Boolean)

fun computeBadges(items: List<TopicItem>, user: UserEntity, streak: Int): List<Badge> {
    val attempts = items.sumOf { it.progress?.attempts ?: 0 }
    val perfect = items.sumOf { it.progress?.perfectRuns ?: 0 }
    val answered = items.sumOf { it.progress?.totalAnswered ?: 0 }
    val completed = items.count { it.status == Status.COMPLETED }
    val best = maxOf(user.bestStreak, streak)
    val allRounder = items.groupBy { it.topic.subject }.let { g ->
        g.isNotEmpty() && g.values.all { l -> l.any { it.status == Status.COMPLETED } }
    }
    return listOf(
        Badge("🚀", "First steps", "Finish your first quiz", attempts > 0),
        Badge("💎", "Perfectionist", "Score 100% on a quiz", perfect > 0),
        Badge("📅", "Daily driver", "Complete a daily challenge", user.dailyCount > 0),
        Badge("🎯", "Interview ready", "Finish a mock interview", user.mockCount > 0),
        Badge("🎓", "All-rounder", "Complete a topic in every subject", allRounder),
        Badge("🔥", "On fire", "Reach a 3-day streak", best >= 3),
        Badge("⚡", "Unstoppable", "Reach a 7-day streak", best >= 7),
        Badge("📖", "Scholar", "Complete 3 topics", completed >= 3),
        Badge("💯", "Century", "Answer 100 questions", answered >= 100),
        Badge("🏆", "Grandmaster", "Complete every topic", items.isNotEmpty() && completed == items.size)
    )
}
