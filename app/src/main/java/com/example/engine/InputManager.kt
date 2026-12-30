package com.example.engine

/**
 * Thread-safe multitouch input state shared between Compose touch controls and the GL simulation loop.
 */
class InputManager {
    @Volatile var joyX: Float = 0f
    @Volatile var joyY: Float = 0f
    @Volatile var running: Boolean = false
    @Volatile var firing: Boolean = false
    @Volatile var steerLeft: Boolean = false
    @Volatile var steerRight: Boolean = false
    @Volatile var gas: Boolean = false
    @Volatile var brake: Boolean = false
    @Volatile var handbrake: Boolean = false
    @Volatile var nitro: Boolean = false
    @Volatile var horn: Boolean = false

    @Volatile private var dodgeQueued = false
    @Volatile private var reloadQueued = false
    @Volatile private var interactQueued = false
    @Volatile private var cameraCycleQueued = false
    @Volatile var orbitDeltaDeg: Float = 0f

    fun queueDodge() { dodgeQueued = true }
    fun queueReload() { reloadQueued = true }
    fun queueInteract() { interactQueued = true }
    fun queueCameraCycle() { cameraCycleQueued = true }

    fun consumeDodge(): Boolean {
        val v = dodgeQueued; dodgeQueued = false; return v
    }
    fun consumeReload(): Boolean {
        val v = reloadQueued; reloadQueued = false; return v
    }
    fun consumeInteract(): Boolean {
        val v = interactQueued; interactQueued = false; return v
    }
    fun consumeCameraCycle(): Boolean {
        val v = cameraCycleQueued; cameraCycleQueued = false; return v
    }

    fun consumeOrbitDelta(): Float {
        val v = orbitDeltaDeg
        orbitDeltaDeg = 0f
        return v
    }

    fun clearAll() {
        joyX = 0f; joyY = 0f
        running = false; firing = false
        steerLeft = false; steerRight = false
        gas = false; brake = false; handbrake = false
        nitro = false; horn = false
        dodgeQueued = false; reloadQueued = false; interactQueued = false
    }
}
