package com.chicken.randomthings;

import com.chicken.randomthings.client.toybox.ToyboxArt;
import com.chicken.randomthings.client.toybox.ToyboxIcons;
import com.chicken.randomthings.client.toybox.ToyboxPages;
import com.chicken.randomthings.client.toybox.ToyboxPhysics;
import com.chicken.randomthings.client.toybox.ToyboxScreen;
import com.chicken.randomthings.registry.ModItems;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import com.chicken.randomthings.toybox.ToyboxProgress;
import com.chicken.randomthings.toybox.ToyboxSection;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Native item opening, sorting gestures, authoritative progress, every guide
 * and resource reload.
 */
@EventBusSubscriber(modid = ChickensRandomThings.MOD_ID, value = Dist.CLIENT)
public final class ToyboxClientSmoke
{

    private static int ticks;
    private static int wait;
    private static volatile int saved = -1;
    private static volatile boolean reloaded;
    private static float struckStart;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event)
    {
        if (!Boolean.getBoolean("chickensrandomthings.toyboxSmoke"))
        {
            return;
        }
        var client = Minecraft.getInstance();
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null)
        {
            return;
        }
        ticks++;
        if (ticks == 40)
        {
            client.options.hideGui = false;
            client.options.pauseOnLostFocus = false;
            client.setScreen(null);
            server.execute(() -> server.getPlayerList().getPlayers().forEach(p ->
            {
                for (int x = -3; x <= 3; x++)
                {
                    for (int z = -3; z <= 3; z++)
                    {
                        server.overworld().setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 3);
                    }
                }
                p.setGameMode(GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
                p.fallDistance = 0;
                p.teleportTo(server.overworld(), .5, 100, .5, 0, 0);
                p.getInventory().clearContent();
                p.getInventory().selected = 0;
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOYBOX.get()));
                p.inventoryMenu.broadcastChanges();
            }));
        }
        else if (ticks == 75)
        {
            capture(client, "toybox-item.png");
        }
        else if (ticks == 80)
        {
            client.player.getInventory().selected = 0;
            open(client);
        }
        else if (ticks == 84)
        {
            capture(client, "toybox-falling.png");
        }
        else if (ticks == 120)
        {
            require(mask(client) == 0, "Fresh player already has toybox progress");
            capture(client, "toybox-outlines.png");
            verifyBoxArtwork(client, true);
            drag(client, ToyboxSection.DIMENSIONS, ToyboxSection.GATES);
        }
        else if (ticks == 125)
        {
            require(mask(client) == 0, "Wrong outline accepted a toy");
            drag(client, ToyboxSection.DIMENSIONS, ToyboxSection.DIMENSIONS);
        }
        else if (ticks == 140)
        {
            require(mask(client) == ToyboxSection.DIMENSIONS.bit(), "Correct drag did not snap");
            capture(client, "toybox-first-toy.png");
            server.execute(() -> saved = ToyboxProgress.get(server).mask(client.player.getUUID()));
        }
        else if (ticks == 150)
        {
            require(saved == ToyboxSection.DIMENSIONS.bit(), "Paused screen did not save progress on the server");
            client.screen.onClose();
            open(client);
        }
        else if (ticks == 170)
        {
            require(mask(client) == ToyboxSection.DIMENSIONS.bit(), "Reopening lost sorted toy");
            clickSection(client, ToyboxSection.DIMENSIONS);
        }
        else if (ticks == 180)
        {
            require(field(screen(client), "reading") == ToyboxSection.DIMENSIONS, "Sorted toy did not open guide");
            capture(client, "toybox-dimensions-guide.png");
            for (int i = 0; i < 10; i++)
            {
                client.screen.keyPressed(263, 0, 0);
            }
            require((int) field(screen(client), "card") == 0, "Guide wrapped before first card");
            client.screen.keyPressed(262, 0, 0);
        }
        else if (ticks == 190)
        {
            require((int) field(screen(client), "card") == 1, "Guide next page did not work");
            capture(client, "toybox-sky-recipe.png");
            for (int i = 0; i < 20; i++)
            {
                client.screen.keyPressed(262, 0, 0);
            }
            require((int) field(screen(client), "card") == 4, "Guide pages wrapped beyond last page");
        }
        else if (ticks == 195)
        {
            client.screen.mouseScrolled(100, 120, 0, -15);
        }
        else if (ticks == 200)
        {
            capture(client, "toybox-color-guide.png");
            require((int) field(screen(client), "scroll") > 0, "Long guide did not scroll");
            client.screen.keyPressed(256, 0, 0);
            var screen = screen(client);
            var bodies = (Map<?, ?>) field(screen, "bodies");
            // Opening an article pauses the tray animation. Pick an already-fallen toy.
            var picked = Arrays.stream(ToyboxSection.values()).filter(s -> s != ToyboxSection.DIMENSIONS)
                    .min(Comparator.comparingDouble(s -> (double) field(bodies.get(s), "delay"))).orElseThrow();
            var body = bodies.get(picked);
            float x = (float) field(body, "x");
            float y = (float) field(body, "y");
            screen.mouseClicked(x, y, 0);
            screen.mouseReleased(x, y, 0);
            require(field(screen, "dragging") == picked, "Click pickup dropped the toy immediately");
            screen.mouseMoved(x + .5, y - .25);
            require(Math.abs((float) field(screen, "dragTargetX") - (x + .5F)) < .01,
                    "Click-picked toy did not follow mouse movement");
            clickSection(client, picked);
            require(mask(client) == (ToyboxSection.DIMENSIONS.bit() | picked.bit()),
                    "Click pickup/place did not sort the toy");
            button(client, "toybox.arrange").onPress();
        }
        else if (ticks == 220)
        {
            require(mask(client) == ToyboxSection.allMask(), "Arrange did not place all toys");
            capture(client, "toybox-complete.png");
            server.execute(() -> saved = ToyboxProgress.get(server).mask(client.player.getUUID()));
            verifyContent(client);
            verifyPaintedToys(client);
            verifyBoxArtwork(client, false);
            ToyboxArtExport.export();
        }
        else if (ticks >= 230 && ticks < 300 && ticks % 10 == 0)
        {
            if (ticks == 250)
            {
                capture(client, "toybox-wooden-gate-recipe.png");
            }
            if (field(screen(client), "reading") != null)
            {
                client.screen.keyPressed(256, 0, 0);
            }
            clickSection(client, ToyboxSection.values()[(ticks - 230) / 10]);
        }
        else if (ticks >= 235 && ticks < 305 && ticks % 10 == 5)
        {
            var group = ToyboxSection.values()[(ticks - 235) / 10];
            capture(client, "toybox-guide-" + group.id() + ".png");
            // Visit every card, retaining the last card for its next rendered frame.
            for (int i = 1; i < group.pages().size(); i++)
            {
                client.screen.keyPressed(262, 0, 0);
            }
        }
        else if (ticks == 249)
        {
            require(field(screen(client), "reading") == ToyboxSection.GATES && (int) field(screen(client), "card") == 3,
                    "Gate section lacks a card");
            client.screen.keyPressed(263, 0, 0);
            client.screen.keyPressed(263, 0, 0);
        }
        else if (ticks == 300)
        {
            client.screen.keyPressed(256, 0, 0);
            clickSection(client, ToyboxSection.BLOOD);
        }
        else if (ticks == 304)
        {
            capture(client, "toybox-blood-guide.png");
        }
        else if (ticks == 305)
        {
            require(saved == ToyboxSection.allMask(), "Arrange did not persist on the server");
            client.screen.onClose();
            client.getConnection().sendCommand("toybox shuffle");
        }
        else if (ticks == 310)
        {
            require(mask(client) == 0, "Shuffle command did not reset and reopen the toybox");
            capture(client, "toybox-shuffled.png");
            server.execute(() -> saved = ToyboxProgress.get(server).mask(client.player.getUUID()));
        }
        else if (ticks == 320)
        {
            require(saved == 0, "Shuffle command did not reset saved progress");
            button(client, "toybox.arrange").onPress();
        }
        else if (ticks == 330)
        {
            client.screen.onClose();
            client.reloadResourcePacks().thenRun(() -> reloaded = true);
        }
        else if (ticks == 350)
        {
            if (!reloaded || client.getOverlay() != null)
            {
                require(++wait < 160, "Resource reload did not finish");
                ticks--;
                return;
            }
            open(client);
        }
        else if (ticks == 370)
        {
            require(mask(client) == ToyboxSection.allMask(), "Reload/reopen lost progress");
            capture(client, "toybox-reloaded.png");
            verifyPaintedToys(client);
            client.options.guiScale().set(2);
            client.resizeDisplay();
        }
        else if (ticks == 385)
        {
            require(mask(client) == ToyboxSection.allMask(), "Resizing lost progress");
            capture(client, "toybox-large.png");
            verifyBoxArtwork(client, false);
            clickSection(client, ToyboxSection.SCRAPING);
        }
        else if (ticks == 395)
        {
            capture(client, "toybox-large-guide.png");
        }
        else if (ticks == 400)
        {
            client.options.guiScale().set(3);
            client.resizeDisplay();
            client.screen.onClose();
            client.getConnection().sendCommand("toybox shuffle");
        }
        else if (ticks == 435)
        {
            verifyBoxArtwork(client, true);
            var screen = screen(client);
            var bodies = (Map<?, ?>) field(screen, "bodies");
            float left = (int) field(screen, "floorLeft");
            float width = (int) field(screen, "floorW");
            float floor = (int) field(screen, "floorBottom");
            float size = (float) field(screen, "looseSize");
            for (var entry : bodies.entrySet())
            {
                var b = (ToyboxPhysics.Body) entry.getValue();
                b.delay = 100000;
                b.y = -1000;
                b.entered = false;
            }
            var a = (ToyboxPhysics.Body) bodies.get(ToyboxSection.GATES);
            var b = (ToyboxPhysics.Body) bodies.get(ToyboxSection.LIGHTS);
            a.delay = b.delay = 0;
            a.entered = b.entered = true;
            a.x = left + width * .28F;
            a.y = b.y = floor - size / 2;
            a.vx = a.vy = b.vx = b.vy = 0;
            a.spin = b.spin = 0;
            b.x = a.x + size * 3.6F;
            struckStart = b.x;
        }
        else if (ticks == 440)
        {
            var screen = screen(client);
            var a = (ToyboxPhysics.Body) ((Map<?, ?>) field(screen, "bodies")).get(ToyboxSection.GATES);
            float x = a.x;
            float y = a.y;
            float travel = (float) field(screen, "looseSize") * 1.4F;
            screen.mouseClicked(x, y, 0);
            // A 50 ms mouse movement, delivered through the actual screen input callbacks.
            setField(screen, "lastDragSample", Util.getMillis() - 50);
            screen.mouseDragged(x + travel, y, 0, travel, 0);
            screen.mouseReleased(x + travel, y, 0);
            require(field(screen, "dragging") == null && a.vx > 200 && mask(client) == 0,
                    "Flick did not release a moving toy, or accidentally sorted it");
        }
        else if (ticks == 445)
        {
            capture(client, "toybox-toss.png");
        }
        else if (ticks == 450)
        {
            var b = (ToyboxPhysics.Body) ((Map<?, ?>) field(screen(client), "bodies")).get(ToyboxSection.LIGHTS);
            require(b.x > struckStart + 3 && mask(client) == 0,
                    "Thrown toy did not push its neighbour, or changed saved progress");
            capture(client, "toybox-collision.png");
            client.screen.onClose();
            server.execute(() -> server.getPlayerList().getPlayers().forEach(p ->
            {
                var data = ToyboxProgress.get(server);
                data.reset(p.getUUID());
                for (var group : ToyboxSection.values())
                {
                    if (group != ToyboxSection.BLOOD)
                    {
                        data.place(p.getUUID(), group.id());
                    }
                }
                ToyboxNetwork.open(p);
            }));
        }
        else if (ticks == 470)
        {
            require(mask(client) == (ToyboxSection.allMask() & ~ToyboxSection.BLOOD.bit()),
                    "New category lost old completed groups");
            verifyBoxArtwork(client, true);
            capture(client, "toybox-new-blood-category.png");
            client.screen.onClose();
            System.out.println("Toybox connected-client smoke passed");
            client.stop();
        }
    }

    private static void verifyContent(Minecraft c)
    {
        require(ToyboxIcons.texture(ToyboxSection.ENCHANTMENTS) == null, "Enchantment book was replaced by a sprite");
        for (var section : ToyboxSection.values())
        {
            for (var id : section.pages())
            {
                require(Language.getInstance().has("toybox.page." + id + ".title")
                        && Language.getInstance().has("toybox.page." + id + ".body"), "Missing guide prose: " + id);
                var page = ToyboxPages.ALL.get(id);
                require(page != null, "Missing page data: " + id);
                for (var stack : page.icons())
                {
                    require(!stack.isEmpty() && c.getItemRenderer().getModel(stack, c.level, c.player, 0) != c
                            .getModelManager().getMissingModel(), "Missing native toy model: " + stack);
                }
                if (page.recipe() != null)
                {
                    require(c.level.getRecipeManager()
                            .byKey(ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, page.recipe()))
                            .isPresent(), "Missing guide recipe: " + page.recipe());
                }
            }
        }
    }

    private static void verifyPaintedToys(Minecraft c)
    {
        var s = screen(c);
        var spots = (Map<?, ?>) field(s, "spots");
        float size = (float) field(s, "toySize");
        double scale = c.getWindow().getGuiScale();
        try (var screenshot = Screenshot.takeScreenshot(c.getMainRenderTarget()))
        {
            for (var section : ToyboxSection.values())
            {
                var texture = ToyboxIcons.texture(section);
                if (texture == null)
                {
                    continue;
                }
                var resource = c.getResourceManager().getResource(texture)
                        .orElseThrow(() -> new IllegalStateException("Missing category art: " + texture));
                try (var stream = resource.open(); var art = NativeImage.read(stream))
                {
                    var spot = spots.get(section);
                    float cx = coordinate(spot, "x");
                    float cy = coordinate(spot, "y");
                    int matches = 0;
                    int samples = 0;
                    for (int y = 1; y < art.getHeight(); y += 2)
                    {
                        for (int x = 1; x < art.getWidth(); x += 2)
                        {
                            int expected = art.getPixelRGBA(x, y);
                            if ((expected >>> 24) != 255)
                            {
                                continue;
                            }
                            int sx = (int) ((cx - size / 2 + (x + .5F) * size / art.getWidth()) * scale);
                            int sy = (int) ((cy - size / 2 + (y + .5F) * size / art.getHeight()) * scale);
                            if ((screenshot.getPixelRGBA(sx, sy) & 0xFFFFFF) == (expected & 0xFFFFFF))
                            {
                                matches++;
                            }
                            samples++;
                        }
                    }
                    require(samples > 0 && matches >= samples * .9,
                            "Painted toy pixels do not match " + section + ": " + matches + "/" + samples);
                }
            }
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static void verifyBoxArtwork(Minecraft c, boolean emptySlots)
    {
        var s = screen(c);
        int left = (int) field(s, "left");
        int top = (int) field(s, "top");
        int width = (int) field(s, "panelW");
        int height = (int) field(s, "panelH");
        int floorLeft = (int) field(s, "floorLeft");
        int floorTop = (int) field(s, "floorTop");
        int floorW = (int) field(s, "floorW");
        int bottom = (int) field(s, "floorBottom");
        require(floorLeft == left + ToyboxArt.FRAME && floorTop == top + ToyboxArt.FRAME
                && floorW == width - ToyboxArt.FRAME * 2 && bottom == top + height - ToyboxArt.FRAME,
                "Physics and painted floor bounds disagree");
        var resource = c.getResourceManager().getResource(ToyboxArt.BOX).orElseThrow();
        double scale = c.getWindow().getGuiScale();
        try (var stream = resource.open();
                var art = NativeImage.read(stream);
                var shot = Screenshot.takeScreenshot(c.getMainRenderTarget()))
        {
            int sx = (int) ((left + width / 2F) * scale);
            int sy = (int) ((top + 20) * scale);
            int sourceY = (int) (((sy + .5) / scale - top) / ToyboxArt.FRAME * ToyboxArt.FLOOR_Y);
            require((shot.getPixelRGBA(sx, sy) & 0xFFFFFF) == (art.getPixelRGBA(350, sourceY) & 0xFFFFFF),
                    "Authored box flap did not render");
            if (emptySlots)
            {
                for (var section : ToyboxSection.values())
                {
                    if ((mask(c) & section.bit()) != 0)
                    {
                        continue;
                    }
                    var spot = ((Map<?, ?>) field(s, "spots")).get(section);
                    float x = coordinate(spot, "x");
                    float y = coordinate(spot, "y");
                    // The centre-slot tooltip can cover the book's upper half after shuffle.
                    if (ToyboxIcons.texture(section) == null)
                    {
                        y += (float) field(s, "toySize") * .3F;
                    }
                    sx = (int) (x * scale);
                    sy = (int) (y * scale);
                    int u = ToyboxArt.FLOOR_X + (int) (((sx + .5) / scale - floorLeft) / floorW * ToyboxArt.FLOOR_W);
                    int v = ToyboxArt.FLOOR_Y
                            + (int) (((sy + .5) / scale - floorTop) / (bottom - floorTop) * ToyboxArt.FLOOR_H);
                    require((shot.getPixelRGBA(sx, sy) & 0xFFFFFF) == (art.getPixelRGBA(u, v) & 0xFFFFFF),
                            "Slot painted over the floor or its seams: " + section);
                }
            }
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static ToyboxScreen screen(Minecraft c)
    {
        require(c.screen instanceof ToyboxScreen, "Native item did not open toybox");
        return (ToyboxScreen) c.screen;
    }

    private static int mask(Minecraft c)
    {
        return (int) field(screen(c), "placed");
    }

    private static Object field(Object o, String name)
    {
        try
        {
            var f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(o);
        }
        catch (ReflectiveOperationException e)
        {
            throw new RuntimeException(e);
        }
    }

    private static void setField(Object o, String name, Object value)
    {
        try
        {
            var f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(o, value);
        }
        catch (ReflectiveOperationException e)
        {
            throw new RuntimeException(e);
        }
    }

    private static float coordinate(Object o, String name)
    {
        try
        {
            var m = o.getClass().getDeclaredMethod(name);
            m.setAccessible(true);
            return ((Number) m.invoke(o)).floatValue();
        }
        catch (ReflectiveOperationException e)
        {
            throw new RuntimeException(e);
        }
    }

    private static void drag(Minecraft c, ToyboxSection toy, ToyboxSection target)
    {
        var s = screen(c);
        var body = ((Map<?, ?>) field(s, "bodies")).get(toy);
        var spot = ((Map<?, ?>) field(s, "spots")).get(target);
        float x = (float) field(body, "x");
        float y = (float) field(body, "y");
        float sx = coordinate(spot, "x");
        float sy = coordinate(spot, "y");
        s.mouseClicked(x, y, 0);
        s.mouseDragged(sx, sy, 0, sx - x, sy - y);
        s.mouseReleased(sx, sy, 0);
    }

    private static void clickSection(Minecraft c, ToyboxSection target)
    {
        var s = screen(c);
        var spot = ((Map<?, ?>) field(s, "spots")).get(target);
        s.mouseClicked(coordinate(spot, "x"), coordinate(spot, "y"), 0);
        s.mouseReleased(coordinate(spot, "x"), coordinate(spot, "y"), 0);
    }

    private static Button button(Minecraft c, String key)
    {
        return c.screen.children().stream()
                .filter(x -> x instanceof Button b && b.getMessage().equals(Component.translatable(key)))
                .map(x -> (Button) x).findFirst().orElseThrow();
    }

    private static void open(Minecraft c)
    {
        c.gameMode.useItem(c.player, InteractionHand.MAIN_HAND);
    }

    private static void capture(Minecraft c, String name)
    {
        try
        {
            var p = c.gameDirectory.toPath().resolve("screenshots").resolve(name);
            Files.createDirectories(p.getParent());
            try (var image = Screenshot.takeScreenshot(c.getMainRenderTarget()))
            {
                image.writeToFile(p);
            }
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
    }

    private static void require(boolean v, String message)
    {
        if (!v)
        {
            throw new IllegalStateException(message);
        }
    }
}
