package com.critter.prototype

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Turns where a visit is ([VisitPose], from Visits.kt) into how the dog looks ([DogPose], drawn by
 * DogDrawing.kt). Keeps the clocks that run from frame to frame: the stride, the wag, the turn from
 * side-on to facing you, where its eyes are. No screen code, so devcheck/dogs.sh uses it too.
 */
class VisitorMotion {
    private var time = 0f
    private var wag = 0f
    private var breath = 0f
    private var stride = 0f
    private var turn = 0f
    private var lookX = 0f
    private var lookY = 0.4f
    private var lid = 0.3f
    private var pawUp = 0f
    private var scratch = 0f
    private var crouch = 0f
    private var started = false

    /** Moves the clocks on by [dt] seconds for [pose]. The first call starts it already turned the right way. */
    fun advance(pose: VisitPose, dt: Float, sleepy: Boolean) {
        val turnTarget = if (pose.view == BodyView.Side) 1f else 0f
        if (!started) {
            turn = turnTarget
            started = true
        }
        time += dt
        wag += dt * wagRate(pose.doing, sleepy)
        breath += dt * (if (pose.doing == VisitDoing.Nap || pose.doing == VisitDoing.Curl) 1.6f else 3f)
        stride += dt * strideRate(pose)
        // Turning from side-on to facing you, or back, takes about a fifth of a second.
        turn = if (pose.view == BodyView.Above) turnTarget else toward(turn, turnTarget, dt * 5f)
        pawUp = toward(pawUp, if (pose.doing == VisitDoing.Bat) 1f else 0f, dt * 6f)
        scratch = toward(scratch, if (pose.doing == VisitDoing.Scratch) 1f else 0f, dt * 5f)
        crouch = toward(crouch, if (pose.doing == VisitDoing.Crouch) 1f else 0f, dt * 4f)
        val target = lookFor(pose)
        lookX += (target.x - lookX) * min(1f, dt * 8f)
        lookY += (target.y - lookY) * min(1f, dt * 8f)
        lid += (target.lid - lid) * min(1f, dt * (if (target.lid < lid) 10f else 1.2f))
    }

    private fun lookFor(pose: VisitPose): Look = when (pose.doing) {
        VisitDoing.LookAround -> lookAroundAt(pose.stepTime)
        // Watching its own paw (the drawing's left, so un-mirror it).
        VisitDoing.Bat -> Look(if (pose.facingRight) 0.8f else -0.8f, -0.2f, 0f)
        VisitDoing.Sniff -> Look(0f, 0.7f, 0.3f)
        VisitDoing.Crouch, VisitDoing.Bow, VisitDoing.Spin -> Look(0f, 0.2f, 0f)
        // At rest: soft eyes, gaze drifting low (as in DogLook.kt).
        else -> Look(sin(time * 0.23f) * 0.35f, 0.4f + sin(time * 0.17f) * 0.15f, 0.3f)
    }

    /** How the dog looks right now. */
    fun dogPose(pose: VisitPose, sleepy: Boolean, species: Species = Species.Dog): DogPose {
        val d = pose.doing
        val mood = when {
            d == VisitDoing.Nap || d == VisitDoing.Curl -> Mood.Napping
            d == VisitDoing.Bow || d == VisitDoing.Spin || d == VisitDoing.Roll -> Mood.Excited
            sleepy -> Mood.Sleepy
            else -> Mood.Happy
        }
        val walking = d == VisitDoing.Walk || d == VisitDoing.Run
        return DogPose(
            mood = mood,
            t = time,
            wag = wag,
            breath = breath,
            stride = stride,
            view = pose.view,
            turn = turn,
            facingRight = pose.facingRight,
            look = Look(lookX, lookY, lid),
            sniffing = d == VisitDoing.Sniff,
            hop = if (walking && pose.view == BodyView.Side) abs(sin(stride)) * (if (d == VisitDoing.Run) 0.9f else 0.5f) else 0f,
            stretch = if (d == VisitDoing.Bow) bowAmount(pose.progress) else 0f,
            circle = if (d == VisitDoing.Spin) spinSqueeze(pose.progress, spinTurns(pose.stepSeconds)) else null,
            heading = pose.angle,
            pawUp = pawUp,
            bat = if (d == VisitDoing.Bat) pawSwing(pose.stepTime, pose.stepSeconds) else 0f,
            reach = if (d == VisitDoing.Swat) pawSwing(pose.stepTime, pose.stepSeconds) else 0f,
            running = d == VisitDoing.Run,
            scratch = scratch,
            crouch = crouch,
            shake = if (d == VisitDoing.Shake) shakeAt(pose.stepTime, pose.progress) else 0f,
            // Rolling the way it's going: clockwise to the right.
            roll = if (d == VisitDoing.Roll) pose.progress * 360f * max(1, (pose.stepSeconds / 0.85f).toInt()) * (if (pose.facingRight) 1f else -1f) else 0f,
            lift = if (d == VisitDoing.Hop) hopHeight(pose.progress) * 30f else 0f,
            curled = d == VisitDoing.Curl,
            happyEyes = d == VisitDoing.Roll,
            species = species,
        )
    }
}

/** The tail: going hard on purpose, slow when sleepy, still asleep or crouched to pounce. */
private fun wagRate(doing: VisitDoing, sleepy: Boolean): Float = when (doing) {
    VisitDoing.Nap, VisitDoing.Curl -> 0f
    VisitDoing.Crouch -> 2f
    VisitDoing.Wag -> 20f
    VisitDoing.Bow, VisitDoing.Spin -> 16f
    VisitDoing.Run -> 13f
    VisitDoing.Bat, VisitDoing.Swat -> 11f
    else -> if (sleepy) 3f else 9f
}

/** How fast the legs go. Seen from above it also steps while turning on the spot. */
private fun strideRate(pose: VisitPose): Float = when (pose.doing) {
    VisitDoing.Walk -> 9f
    VisitDoing.Run -> if (pose.view == BodyView.Above) 15f else 17f
    else -> 0f
}

private fun toward(value: Float, target: Float, step: Float): Float =
    if (value < target) min(target, value + step) else max(target, value - step)

/** How much what's being pawed at wobbles right now, signed by which way it's knocked. 0 if nothing. */
fun pokeNow(pose: VisitPose): Float {
    val poke = pose.poke ?: return 0f
    return pokeWobble(pose.stepTime, pose.stepSeconds) * poke.push
}
