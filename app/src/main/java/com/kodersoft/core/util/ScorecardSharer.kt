package com.kodersoft.core.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.kodersoft.games.bowling.BowlingRulesEngine
import com.kodersoft.core.model.MatchScorecardDetail
import com.kodersoft.core.model.PlayerScorecardEntry
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScorecardSharer {

    fun shareScorecard(context: Context, scorecard: MatchScorecardDetail) {
        val shareText = buildTextSummary(scorecard)
        val imageFile = runCatching { renderAndSaveScorecardPng(context, scorecard) }.getOrNull()

        val intent = if (imageFile != null && imageFile.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    if (scorecard.hasPerfect300) {
                        "StrikeMotion — PERFECT 300 GAME!"
                    } else {
                        "StrikeMotion Scorecard — ${scorecard.winnerName} (${scorecard.winnerScore})"
                    }
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "StrikeMotion Scorecard — ${scorecard.winnerName} (${scorecard.winnerScore})"
                )
            }
        }

        val chooser = Intent.createChooser(intent, "Share Bowling Scorecard")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    fun buildTextSummary(scorecard: MatchScorecardDetail): String {
        val fmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        val dateStr = fmt.format(Date(scorecard.timestampMs))
        val laneName = scorecard.specialLaneId?.takeIf { it.isNotBlank() }?.let { "Lane $it" }
        val sb = StringBuilder()

        if (scorecard.hasPerfect300) {
            sb.appendLine("PERFECT 300 GAME in StrikeMotion!")
        } else {
            sb.appendLine("StrikeMotion Bowling Scorecard")
        }
        val modeLabel = buildString {
            append(scorecard.gameMode.label)
            append(" (${scorecard.frameCount} frames)")
            if (laneName != null) append(" • $laneName")
        }
        sb.appendLine("$modeLabel • $dateStr")
        sb.appendLine()

        val sorted = scorecard.players.sortedByDescending { it.finalScore }
        sorted.forEachIndexed { idx, p ->
            val rankPrefix = "#${idx + 1}"
            val aiTag = if (p.isAi) " [CPU]" else ""
            val bumperTag = if (p.bumpersUsed) " [Bumpers]" else ""
            val perfectTag = if (p.isPerfect300) " ★ PERFECT 300!" else ""
            sb.appendLine(
                "$rankPrefix ${p.playerName}$aiTag: ${p.finalScore} pts " +
                    "(${p.strikes}X, ${p.spares}/)$bumperTag$perfectTag"
            )
            if (p.frames.isNotEmpty()) {
                val frameTokens = p.frames.joinToString(" | ") { f ->
                    val totalFrames = p.frames.size
                    val r1 = BowlingRulesEngine.formatRollSymbol(f.frameNumber, 0, f.rolls, totalFrames)
                    val r2 = BowlingRulesEngine.formatRollSymbol(f.frameNumber, 1, f.rolls, totalFrames)
                    val r3 = if (f.frameNumber == totalFrames) {
                        BowlingRulesEngine.formatRollSymbol(f.frameNumber, 2, f.rolls, totalFrames)
                    } else ""
                    val rollsStr = listOf(r1, r2, r3).filter { it.isNotEmpty() }.joinToString("")
                    val totalStr = f.cumulativeScore?.toString() ?: "-"
                    "F${f.frameNumber}:$rollsStr($totalStr)"
                }
                sb.appendLine("   $frameTokens")
            }
        }
        return sb.toString().trim()
    }

    private fun renderAndSaveScorecardPng(context: Context, scorecard: MatchScorecardDetail): File {
        val bitmap = renderScorecardBitmap(scorecard)
        val dir = File(context.cacheDir, "shared_scorecards").apply { mkdirs() }
        // Keep cache tidy (max 10 recent shared images)
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }

        val outFile = File(dir, "strikemotion_scorecard_${scorecard.matchId}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
            stream.flush()
        }
        bitmap.recycle()
        return outFile
    }

    private fun renderScorecardBitmap(scorecard: MatchScorecardDetail): Bitmap {
        val width = 1200
        val players = scorecard.players.sortedByDescending { it.finalScore }
        val bannerExtra = if (scorecard.hasPerfect300) 92 else 0
        val headerHeight = 196 + bannerExtra
        val rowHeight = 205
        val rowGap = 22
        val footerHeight = 76
        val contentHeight = players.size.coerceAtLeast(1) * (rowHeight + rowGap)
        val height = (headerHeight + contentHeight + footerHeight + 36).coerceAtLeast(520)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep arcade midnight gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#0C182D"),
                    Color.parseColor("#132645"),
                    Color.parseColor("#0B1628")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Top gold-coral accent bar
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 0f,
                Color.parseColor("#FF5C39"),
                Color.parseColor("#FFBE0B"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 12f, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B6C8E2")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // Brand title & metadata
        canvas.drawText("STRIKEMOTION", 48f, 84f, titlePaint)
        val fmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        val laneName = scorecard.specialLaneId?.takeIf { it.isNotBlank() }?.let { "Lane $it" }
        val metaText = buildString {
            append(scorecard.gameMode.label)
            append("  •  ")
            append("${scorecard.frameCount} Frames")
            if (laneName != null) append("  •  $laneName")
            append("  •  ")
            append(fmt.format(Date(scorecard.timestampMs)))
        }
        canvas.drawText(metaText, 48f, 128f, subtitlePaint)

        // Winner pill on top right
        val winnerRect = RectF(width - 420f, 44f, width - 48f, 126f)
        pillBgPaint.color = Color.parseColor("#243A5E")
        canvas.drawRoundRect(winnerRect, 22f, 22f, pillBgPaint)
        val winnerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#FFBE0B")
        }
        canvas.drawRoundRect(winnerRect, 22f, 22f, winnerBorder)
        pillTextPaint.color = Color.parseColor("#FFBE0B")
        pillTextPaint.textSize = 20f
        canvas.drawText("MATCH WINNER", winnerRect.centerX(), winnerRect.top + 32f, pillTextPaint)
        pillTextPaint.color = Color.WHITE
        pillTextPaint.textSize = 28f
        val winnerLabel = "${scorecard.winnerName.take(14)} — ${scorecard.winnerScore}"
        canvas.drawText(winnerLabel, winnerRect.centerX(), winnerRect.top + 67f, pillTextPaint)

        // Perfect 300 Game celebration banner
        if (scorecard.hasPerfect300) {
            val bannerRect = RectF(48f, 152f, width - 48f, 226f)
            val goldGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bannerRect.left, 0f, bannerRect.right, 0f,
                    Color.parseColor("#FF9E00"),
                    Color.parseColor("#FFE066"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(bannerRect, 20f, 20f, goldGrad)
            val perfectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1300")
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("★  PERFECT 300 GAME!  ★", bannerRect.centerX(), bannerRect.centerY() + 12f, perfectPaint)
        }

        // Player scorecard cards
        var curY = headerHeight.toFloat()
        players.forEachIndexed { idx, player ->
            drawPlayerScorecardRow(
                canvas = canvas,
                player = player,
                rank = idx + 1,
                left = 48f,
                top = curY,
                cardWidth = width - 96f,
                cardHeight = rowHeight.toFloat(),
                fallbackFrameCount = scorecard.frameCount
            )
            curY += rowHeight + rowGap
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7E95B8")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Bowled with StrikeMotion • Camera & Arcade Bowling",
            width / 2f,
            height - 32f,
            footerPaint
        )
        return bitmap
    }

    private fun drawPlayerScorecardRow(
        canvas: Canvas,
        player: PlayerScorecardEntry,
        rank: Int,
        left: Float,
        top: Float,
        cardWidth: Float,
        cardHeight: Float,
        fallbackFrameCount: Int
    ) {
        val cardRect = RectF(left, top, left + cardWidth, top + cardHeight)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#182B4B")
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (rank == 1 || player.isPerfect300) 3.5f else 2f
            color = when {
                player.isPerfect300 -> Color.parseColor("#FFBE0B")
                rank == 1 -> Color.parseColor("#00D4FF")
                else -> Color.parseColor("#2B446E")
            }
        }
        canvas.drawRoundRect(cardRect, 24f, 24f, cardBg)
        canvas.drawRoundRect(cardRect, 24f, 24f, cardBorder)

        // Ball color indicator dot
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = player.ballTheme.primaryColor.toArgb()
        }
        canvas.drawCircle(left + 38f, top + 40f, 16f, dotPaint)

        // Player name + badges
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val suffix = buildString {
            if (player.isAi) append(" • CPU")
            if (player.bumpersUsed) append(" • Bumpers")
        }
        canvas.drawText("#$rank ${player.playerName}$suffix", left + 68f, top + 50f, namePaint)

        // Stats + Final Score on right
        val statsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B6C8E2")
            textSize = 23f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "${player.strikes} Strikes  •  ${player.spares} Spares",
            left + cardWidth - 150f,
            top + 48f,
            statsPaint
        )

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (player.isPerfect300) Color.parseColor("#FFBE0B") else Color.parseColor("#00E0A4")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${player.finalScore}", left + cardWidth - 28f, top + 54f, scorePaint)

        // Frame grid
        val frames = player.frames
        val gridTop = top + 74f
        val gridBottom = top + cardHeight - 20f
        val gridLeft = left + 22f
        val gridWidth = cardWidth - 44f

        if (frames.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8CA3C7")
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Summary match record ($fallbackFrameCount frames) — Final Score: ${player.finalScore}",
                left + cardWidth / 2f,
                (gridTop + gridBottom) / 2f + 8f,
                emptyPaint
            )
            return
        }

        val totalFrames = frames.size
        val cellGap = 6f
        // Last frame slightly wider to accommodate 3 rolls
        val weightSum = (totalFrames - 1) * 1.0f + 1.32f
        val unitWidth = (gridWidth - cellGap * (totalFrames - 1)) / weightSum

        val cellBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F1E37") }
        val cellBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.parseColor("#2B446E")
        }
        val frameNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8CA3C7")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val rollPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        var x = gridLeft
        frames.forEachIndexed { i, frame ->
            val isLast = i == totalFrames - 1
            val cellW = unitWidth * (if (isLast) 1.32f else 1.0f)
            val rect = RectF(x, gridTop, x + cellW, gridBottom)
            canvas.drawRoundRect(rect, 10f, 10f, cellBg)
            canvas.drawRoundRect(rect, 10f, 10f, cellBorder)

            // Frame header number
            canvas.drawText("${frame.frameNumber}", rect.centerX(), rect.top + 22f, frameNumPaint)

            // Roll symbols row
            val slots = if (isLast) 3 else 2
            val r1 = BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 0, frame.rolls, totalFrames)
            val r2 = BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 1, frame.rolls, totalFrames)
            val r3 = if (isLast) BowlingRulesEngine.formatRollSymbol(frame.frameNumber, 2, frame.rolls, totalFrames) else ""
            val symbols = if (isLast) listOf(r1, r2, r3) else listOf(r1, r2)
            val slotW = cellW / slots
            symbols.forEachIndexed { sIdx, sym ->
                if (sym.isNotEmpty()) {
                    rollPaint.color = when (sym) {
                        "X" -> Color.parseColor("#FF5C39")
                        "/" -> Color.parseColor("#00D4FF")
                        "-" -> Color.parseColor("#7E95B8")
                        else -> Color.WHITE
                    }
                    canvas.drawText(sym, rect.left + slotW * (sIdx + 0.5f), rect.top + 56f, rollPaint)
                }
            }

            // Cumulative score
            val scoreStr = frame.cumulativeScore?.toString() ?: ""
            canvas.drawText(scoreStr, rect.centerX(), rect.bottom - 14f, totalPaint)
            x += cellW + cellGap
        }
    }
}
