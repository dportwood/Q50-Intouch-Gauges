package com.q50intouch.gauges.core;

/**
 * Critically damped spring: values glide to their target without overshoot, the way
 * Apple's system animations settle. Implicit integration, so it is stable for any frame time.
 */
public final class Spring {
    public float value = Float.NaN;
    public float velocity;
    private final float omega;

    public Spring(float omega) { this.omega = omega; }

    public float update(float target, float dt) {
        if (Float.isNaN(target)) { value = Float.NaN; velocity = 0; return value; }
        if (Float.isNaN(value) || dt <= 0) { value = target; velocity = 0; return value; }
        if (dt > 0.25f) dt = 0.25f;
        float f = 1f + 2f * dt * omega;
        float oo = omega * omega;
        float hoo = dt * oo;
        float hhoo = dt * hoo;
        float inv = 1f / (f + hhoo);
        float x = (f * value + dt * velocity + hhoo * target) * inv;
        float v = (velocity + hoo * (target - value)) * inv;
        value = x;
        velocity = v;
        return value;
    }
}
