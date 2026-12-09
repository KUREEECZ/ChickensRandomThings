package com.chicken.randomthings;

import com.chicken.randomthings.client.toybox.ToyboxPhysics;
import com.chicken.randomthings.client.toybox.ToyboxPhysics.Body;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToyboxPhysicsGameTests
{

    private static final ToyboxPhysics.Bounds BOX = new ToyboxPhysics.Bounds(0, 0, 320, 180);

    private static Body body(float x, float y, float vx, float vy)
    {
        var b = new Body();
        b.x = x;
        b.y = y;
        b.vx = vx;
        b.vy = vy;
        b.entered = true;
        return b;
    }

    @GameTest(template = "empty")
    public static void circlesTransferMomentumWithoutOverlapping(GameTestHelper h)
    {
        var a = body(40, 70, 360, 0);
        var b = body(100, 70, 0, 0);
        for (int i = 0; i < 30; i++)
        {
            ToyboxPhysics.advance(List.of(a, b), null, 0, 0, 1 / 120F, 12, BOX);
            h.assertTrue(Math.hypot(a.x - b.x, a.y - b.y) >= 23.95, "Circle collision left toys overlapping");
        }
        h.assertTrue(b.vx > 100 && a.vx < b.vx, "Throw did not transfer momentum to the other toy");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void highSpeedThrowsStayInsideAndSettle(GameTestHelper h)
    {
        var b = body(160, 80, 900, -850);
        b.spin = 500;
        boolean bounced = false;
        for (int i = 0; i < 720; i++)
        {
            float before = b.vx;
            ToyboxPhysics.advance(List.of(b), null, 0, 0, 1 / 120F, 12, BOX);
            bounced |= before * b.vx < 0;
            h.assertTrue(Float.isFinite(b.x + b.y + b.vx + b.vy + b.angle + b.spin) && b.x >= 12 && b.x <= 308
                    && b.y >= 12 && b.y <= 168, "Thrown toy escaped the box or became invalid");
        }
        h.assertTrue(bounced && Math.abs(b.vx) < 2 && Math.abs(b.vy) < 2 && Math.abs(b.spin) < 3,
                "Wall bounce or settling failed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void heldToySweepsThroughNeighboursAndSpawnEntersFromAbove(GameTestHelper h)
    {
        var held = body(40, 90, 0, 0);
        var other = body(90, 90, 0, 0);
        ToyboxPhysics.advance(List.of(held, other), held, 160, 90, .02F, 12, BOX);
        h.assertTrue(Math.abs(held.x - 160) < .01 && other.x > 175 && other.vx > 0,
                "Dragged circle teleported through another toy or lost its grab");
        var falling = body(200, -30, 0, 0);
        falling.entered = false;
        ToyboxPhysics.advance(List.of(falling), null, 0, 0, 1 / 120F, 12, BOX);
        h.assertTrue(falling.y < 0, "Initial drop was clamped against the inside of the top wall");
        for (int i = 0; i < 240; i++)
        {
            ToyboxPhysics.advance(List.of(falling), null, 0, 0, 1 / 120F, 12, BOX);
        }
        h.assertTrue(falling.entered && falling.y >= 12 && falling.y <= 168, "Initial drop never entered the box");
        h.succeed();
    }
}
