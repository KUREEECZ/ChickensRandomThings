package com.chicken.randomthings.client.toybox;

import java.util.List;

/**
 * Small, bounded 2D circle simulation, measured in GUI pixels and seconds. No
 * world objects.
 */
public final class ToyboxPhysics
{

    public static final float MAX_SPEED = 1100;

    public static final class Body
    {

        public float x;
        public float y;
        public float vx;
        public float vy;
        public float angle;
        public float spin;
        public double delay;
        public boolean entered;
    }

    public record Bounds(float left, float top, float right, float bottom)
    {
    }

    public static void advance(List<Body> bodies, Body held, float targetX, float targetY, float seconds, float radius,
            Bounds bounds)
    {
        if (!Float.isFinite(seconds) || seconds <= 0 || bodies.isEmpty())
        {
            return;
        }
        float dt = Math.min(.05F, seconds);
        float fromX = held == null ? 0 : held.x;
        float fromY = held == null ? 0 : held.y;
        targetX = Math.clamp(targetX, bounds.left + radius, bounds.right - radius);
        targetY = Math.clamp(targetY, bounds.top + radius, bounds.bottom - radius);
        float travel = held == null ? 0 : (float) Math.hypot(targetX - fromX, targetY - fromY);
        // Sweep a held toy through the other circles, including large cursor jumps.
        int steps = Math.clamp(Math.max((int) Math.ceil(dt * 120), (int) Math.ceil(travel / (radius * .6F))), 1, 64);
        float h = dt / steps;
        if (held != null)
        {
            held.vx = (targetX - fromX) / dt;
            held.vy = (targetY - fromY) / dt;
            limit(held);
            held.entered = true;
        }
        for (int step = 1; step <= steps; step++)
        {
            for (var b : bodies)
            {
                if (b == held)
                {
                    b.x = fromX + (targetX - fromX) * step / steps;
                    b.y = fromY + (targetY - fromY) * step / steps;
                }
                else
                {
                    float drag = (float) Math.exp(-.3F * h);
                    b.vx *= drag;
                    b.vy = b.vy * drag + 600 * h;
                    limit(b);
                    b.x += b.vx * h;
                    b.y += b.vy * h;
                    b.angle = (b.angle + b.spin * h) % 360;
                    b.spin *= (float) Math.exp(-.65F * h);
                    walls(b, radius, bounds, h);
                }
            }
            for (int iteration = 0; iteration < 4; iteration++)
            {
                for (int a = 0; a < bodies.size(); a++)
                {
                    for (int b = a + 1; b < bodies.size(); b++)
                    {
                        collide(bodies.get(a), bodies.get(b), held, radius);
                    }
                }
                for (var b : bodies)
                {
                    if (b != held)
                    {
                        walls(b, radius, bounds, 0);
                    }
                }
            }
        }
    }

    private static void walls(Body b, float r, Bounds box, float dt)
    {
        if (b.y >= box.top + r)
        {
            b.entered = true;
        }
        if (b.x < box.left + r)
        {
            b.x = box.left + r;
            if (b.vx < 0)
            {
                b.vx *= -.6F;
                b.spin += b.vy * .08F;
            }
        }
        if (b.x > box.right - r)
        {
            b.x = box.right - r;
            if (b.vx > 0)
            {
                b.vx *= -.6F;
                b.spin -= b.vy * .08F;
            }
        }
        if (b.entered && b.y < box.top + r)
        {
            b.y = box.top + r;
            if (b.vy < 0)
            {
                b.vy *= -.55F;
            }
        }
        if (b.y >= box.bottom - r - .01F)
        {
            b.y = box.bottom - r;
            if (b.vy > 0)
            {
                if (b.vy > 35)
                {
                    b.spin += b.vx * .2F;
                    b.vy *= -.45F;
                }
                else
                {
                    b.vy = 0;
                }
            }
            float friction = (float) Math.exp(-7 * dt);
            b.vx *= friction;
            b.spin *= friction;
            if (Math.abs(b.vx) < 2)
            {
                b.vx = 0;
            }
            if (Math.abs(b.spin) < 3)
            {
                b.spin = 0;
            }
        }
        b.spin = Math.clamp(b.spin, -600, 600);
    }

    private static void collide(Body a, Body b, Body held, float radius)
    {
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float diameter = radius * 2;
        float dist2 = dx * dx + dy * dy;
        if (dist2 >= diameter * diameter)
        {
            return;
        }
        float distance = (float) Math.sqrt(dist2);
        float nx = distance < .0001F ? 1 : dx / distance;
        float ny = distance < .0001F ? 0 : dy / distance;
        float ma = a == held ? 0 : 1;
        float mb = b == held ? 0 : 1;
        float total = ma + mb;
        if (total == 0)
        {
            return;
        }
        float correction = (diameter - distance + .001F) / total;
        a.x -= nx * correction * ma;
        a.y -= ny * correction * ma;
        b.x += nx * correction * mb;
        b.y += ny * correction * mb;
        float relative = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
        if (relative >= 0)
        {
            return;
        }
        float impulse = -(1 + (relative < -40 ? .55F : 0)) * relative / total;
        a.vx -= impulse * nx * ma;
        a.vy -= impulse * ny * ma;
        b.vx += impulse * nx * mb;
        b.vy += impulse * ny * mb;
        float tangent = (b.vx - a.vx) * -ny + (b.vy - a.vy) * nx;
        float friction = Math.clamp(-tangent * .12F, -impulse * .25F, impulse * .25F);
        a.vx += friction * ny * ma;
        a.vy -= friction * nx * ma;
        b.vx -= friction * ny * mb;
        b.vy += friction * nx * mb;
        a.spin -= friction / radius * 57.3F * ma;
        b.spin -= friction / radius * 57.3F * mb;
        limit(a);
        limit(b);
    }

    public static void limit(Body b)
    {
        float speed = (float) Math.hypot(b.vx, b.vy);
        if (speed > MAX_SPEED)
        {
            b.vx *= MAX_SPEED / speed;
            b.vy *= MAX_SPEED / speed;
        }
    }

    private ToyboxPhysics()
    {
    }
}
