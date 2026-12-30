package com.example.engine

import com.example.audio.AudioManager
import com.example.data.AuctionLot
import com.example.data.AuctionRivalState
import com.example.data.AuctionSnapshot
import com.example.data.Currency
import com.example.data.VillainType
import kotlin.random.Random

/**
 * Playable billionaire auction state machine with distinct AI rival personalities:
 * - Black Panther: calm, strategic, waits for final seconds
 * - Black Tiger: aggressive, big jumps early
 * - Chhote Boss: unpredictable bluffing & surprise bids
 */
class AuctionEngine(private val audio: AudioManager) {
    private var lot: AuctionLot? = null
    private var currentBid = 0L
    private var currentLeader = "House"
    private var countdown = 14f
    private var lastTickSec = 14
    private var round = 1
    private var phase = "BIDDING"
    private val history = ArrayList<String>()
    private var rivals = mutableListOf<AuctionRivalState>()
    private var nextRivalBidTimer = 2.8f
    private var gavelAnim = 0f
    private var crowdEnergy = 0.25f
    private var finishedCallback: ((won: Boolean, paidCrore: Long, lot: AuctionLot) -> Unit)? = null
    private var playerWalletProvider: () -> Long = { 0L }
    private var ended = false

    val isActive: Boolean get() = lot != null

    fun start(
        auctionLot: AuctionLot,
        walletProvider: () -> Long,
        onFinished: (won: Boolean, paidCrore: Long, lot: AuctionLot) -> Unit,
    ) {
        lot = auctionLot
        playerWalletProvider = walletProvider
        finishedCallback = onFinished
        currentBid = auctionLot.startingBid
        currentLeader = "Opening Bid"
        countdown = 14f
        lastTickSec = 14
        round = 1
        phase = "BIDDING"
        ended = false
        gavelAnim = 0f
        crowdEnergy = 0.35f
        history.clear()
        history.add("Opening lot: ${auctionLot.title} at ${Currency.format(currentBid)}")
        val scale = auctionLot.reserveBid
        rivals = mutableListOf(
            AuctionRivalState(VillainType.BLACK_PANTHER, (scale * 1.15f).toLong().coerceAtLeast(18_000L), "Observing"),
            AuctionRivalState(VillainType.BLACK_TIGER, (scale * 0.95f).toLong().coerceAtLeast(14_000L), "Ready"),
            AuctionRivalState(VillainType.CHHOTE_BOSS, (scale * 1.05f).toLong().coerceAtLeast(16_000L), "Smirking"),
        )
        nextRivalBidTimer = 3.0f
        audio.playRoyalBass()
    }

    fun placePlayerBid(incrementCrore: Long, allIn: Boolean = false): String? {
        val activeLot = lot ?: return null
        if (ended) return null
        val wallet = playerWalletProvider()
        val desiredBid = if (allIn) wallet else currentBid + incrementCrore
        if (desiredBid <= currentBid) {
            return "Bid must exceed ${Currency.format(currentBid)}"
        }
        if (desiredBid > wallet) {
            return "Insufficient Arab-Kharab Dollars (${Currency.format(wallet)})"
        }
        currentBid = desiredBid
        currentLeader = "Sheru Bhai"
        round++
        countdown = if (allIn) 6.5f else 10f
        lastTickSec = countdown.toInt()
        phase = "BIDDING"
        gavelAnim = 0.2f
        crowdEnergy = (crowdEnergy + 0.28f).coerceAtMost(1f)
        val tag = if (allIn) "ALL-IN!" else "+${Currency.format(incrementCrore)}"
        history.add(0, "Sheru Bhai bids ${Currency.format(currentBid)} ($tag)")
        if (history.size > 10) history.removeAt(history.lastIndex)
        nextRivalBidTimer = if (allIn) 3.4f else 2.2f + Random.nextFloat() * 1.9f
        audio.playClick()
        audio.playCrowdCheer()
        return if (activeLot.reserveBid > 0 && currentBid >= activeLot.reserveBid * 1.15f) {
            "Rivals stunned!"
        } else null
    }

    fun update(dt: Float) {
        val activeLot = lot ?: return
        if (ended) {
            gavelAnim = Math3D.damp(gavelAnim, 1f, 8f, dt)
            return
        }
        gavelAnim = Math3D.damp(gavelAnim, 0f, 5f, dt)
        crowdEnergy = Math3D.damp(crowdEnergy, 0.28f, 0.8f, dt)

        countdown -= dt
        val whole = countdown.toInt().coerceAtLeast(0)
        if (whole != lastTickSec && whole in 1..6) {
            lastTickSec = whole
            audio.playCountdownTick(urgent = whole <= 3)
        }

        phase = when {
            countdown <= 2.2f -> "GOING_TWICE"
            countdown <= 5.0f -> "GOING_ONCE"
            else -> "BIDDING"
        }

        // Rival AI bidding logic
        nextRivalBidTimer -= dt
        if (nextRivalBidTimer <= 0f && countdown > 1.0f) {
            attemptRivalBid(activeLot)
        }

        if (countdown <= 0f) {
            ended = true
            gavelAnim = 1f
            audio.playGavelSlam()
            val won = currentLeader == "Sheru Bhai"
            phase = if (won) "SOLD" else "LOST"
            if (won) {
                audio.playVictoryFanfare()
                history.add(0, "SOLD to Sheru Bhai for ${Currency.format(currentBid)}!")
            } else {
                history.add(0, "LOST — $currentLeader took ${activeLot.title}")
            }
            finishedCallback?.invoke(won, if (won) currentBid else 0L, activeLot)
        }
    }

    private fun attemptRivalBid(activeLot: AuctionLot) {
        val candidates = rivals.indices.filter { idx ->
            val r = rivals[idx]
            r.active && r.villain.displayName != currentLeader && r.balanceCrore > currentBid + 100L
        }
        if (candidates.isEmpty()) {
            nextRivalBidTimer = 4f
            return
        }
        // Choose rival personality behavior
        val idx = candidates[Random.nextInt(candidates.size)]
        val r = rivals[idx]
        val playerLeads = currentLeader == "Sheru Bhai"
        val stopThreshold = when (r.villain) {
            VillainType.BLACK_PANTHER -> activeLot.reserveBid * 1.08f
            VillainType.BLACK_TIGER -> activeLot.reserveBid * 0.96f
            VillainType.CHHOTE_BOSS -> activeLot.reserveBid * 1.02f
        }
        val shouldRaise = when {
            !playerLeads && currentBid < activeLot.reserveBid * 0.72f -> Random.nextFloat() < 0.75f
            currentBid >= stopThreshold -> false
            playerLeads && r.villain == VillainType.BLACK_PANTHER && countdown > 5.5f -> Random.nextFloat() < 0.35f
            else -> Random.nextFloat() < 0.62f
        }

        if (!shouldRaise) {
            rivals[idx] = r.copy(
                lastAction = if (currentBid >= stopThreshold) "Folded" else "Hesitating",
                active = currentBid < stopThreshold,
            )
            nextRivalBidTimer = 2.0f + Random.nextFloat() * 1.6f
            return
        }

        val jump = when (r.villain) {
            VillainType.BLACK_TIGER -> 1_000L + (Random.nextInt(4) * 500L)
            VillainType.CHHOTE_BOSS -> if (Random.nextFloat() < 0.35f) Currency.ONE_ARAB_KHARAB else 400L + Random.nextInt(3) * 300L
            VillainType.BLACK_PANTHER -> 250L + (Random.nextInt(4) * 250L)
        }
        val newBid = (currentBid + jump).coerceAtMost(r.balanceCrore)
        if (newBid <= currentBid) {
            rivals[idx] = r.copy(lastAction = "Out of Funds", active = false)
            return
        }
        currentBid = newBid
        currentLeader = r.villain.displayName
        round++
        countdown = 9.5f
        lastTickSec = 9
        crowdEnergy = (crowdEnergy + 0.18f).coerceAtMost(1f)
        val remark = when (r.villain) {
            VillainType.BLACK_PANTHER -> "Raised +${Currency.format(jump)}"
            VillainType.BLACK_TIGER -> "Roared +${Currency.format(jump)}"
            VillainType.CHHOTE_BOSS -> "Bluff? +${Currency.format(jump)}"
        }
        rivals[idx] = r.copy(lastAction = remark)
        history.add(0, "${r.villain.displayName}: ${Currency.format(currentBid)} ($remark)")
        if (history.size > 10) history.removeAt(history.lastIndex)
        audio.playCountdownTick(urgent = false)
        nextRivalBidTimer = 2.6f + Random.nextFloat() * 2.2f
    }

    fun snapshot(): AuctionSnapshot? {
        val activeLot = lot ?: return null
        return AuctionSnapshot(
            lot = activeLot,
            currentBidCrore = currentBid,
            currentLeader = currentLeader,
            countdownSec = countdown.coerceAtLeast(0f),
            round = round,
            phase = phase,
            history = history.toList(),
            rivals = rivals.toList(),
            isPlayerLeading = currentLeader == "Sheru Bhai",
            gavelAnim = gavelAnim,
            crowdEnergy = crowdEnergy,
        )
    }

    fun close() {
        lot = null
        finishedCallback = null
    }
}
