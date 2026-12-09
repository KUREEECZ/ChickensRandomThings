package com.chicken.randomthings.client.toybox;

import com.chicken.randomthings.client.toybox.ToyboxPhysics.Body;
import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.toybox.ToyboxItem;
import com.chicken.randomthings.toybox.ToyboxNetwork;
import com.chicken.randomthings.toybox.ToyboxSection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A small GUI-only sorting toybox with painted categories and a native
 * enchantment book.
 */
public final class ToyboxScreen extends Screen
{

    private static final int INK = 0xFF24211D;
    private static final int SECONDARY_INK = 0xFF4F3B26;
    private static final int PER_PAGE = 8;
    private final long token;
    private int placed;
    private int boxPage;
    private int card;
    private int scroll;
    private ToyboxSection reading;
    private ToyboxSection dragging;
    private final EnumMap<ToyboxSection, Body> bodies = new EnumMap<>(ToyboxSection.class);
    private final EnumMap<ToyboxSection, Spot> spots = new EnumMap<>(ToyboxSection.class);
    private final EnumMap<ToyboxSection, ItemStack> icons = new EnumMap<>(ToyboxSection.class);
    private final EnumMap<ToyboxSection, ItemStack> ghosts = new EnumMap<>(ToyboxSection.class);
    private long started;
    private long lastFrame;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int floorLeft;
    private int floorTop;
    private int floorW;
    private int floorBottom;
    private int bodyRight;
    private int bodyTop;
    private int bodyBottom;
    private float toySize;
    private float looseSize;
    private float pressX;
    private float pressY;
    private float dragTargetX;
    private float dragTargetY;
    private float grabX;
    private float grabY;
    private float pointerX;
    private float pointerY;
    private float flickVX;
    private float flickVY;
    private long lastDragSample;
    private long lastMotion;
    private boolean moved;
    private int textMax;
    private ItemStack hovered = ItemStack.EMPTY;

    private record Spot(float x, float y)
    {
    }

    public ToyboxScreen(long token, int placed)
    {
        super(Component.translatable("item.chickensrandomthings.toybox"));
        this.token = token;
        this.placed = placed & ToyboxSection.allMask();
        for (var section : ToyboxSection.values())
        {
            var icon = section.icon();
            icons.put(section, icon);
            var ghost = icon.copy();
            ghost.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
            ghosts.put(section, ghost);
        }
    }

    public static void open(ToyboxNetwork.Open p)
    {
        Minecraft.getInstance().setScreen(new ToyboxScreen(p.token(), p.placed()));
    }

    public static void progress(ToyboxNetwork.Progress p)
    {
        if (Minecraft.getInstance().screen instanceof ToyboxScreen screen && screen.token == p.token())
        {
            screen.placed = p.placed() & ToyboxSection.allMask();
            screen.rebuild();
        }
    }

    @Override
    public boolean isPauseScreen()
    {
        return true;
    }

    @Override
    protected void init()
    {
        panelW = Math.min(width - 16, 700);
        panelH = Math.min(height - 16, 430);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        floorLeft = left + ToyboxArt.FRAME;
        floorTop = top + ToyboxArt.FRAME;
        floorW = panelW - ToyboxArt.FRAME * 2;
        floorBottom = top + panelH - ToyboxArt.FRAME;
        toySize = Math.min(43, Math.max(24, (floorBottom - floorTop - 35) / 2F - 22));
        looseSize = Math.min(31, toySize);
        dragging = null;
        layout();
        rebuild();
    }

    private List<ToyboxSection> visible()
    {
        var all = List.of(ToyboxSection.values());
        return all.subList(boxPage * PER_PAGE, Math.min(all.size(), (boxPage + 1) * PER_PAGE));
    }

    private boolean done(ToyboxSection section)
    {
        return (placed & section.bit()) != 0;
    }

    private void layout()
    {
        spots.clear();
        bodies.clear();
        started = lastFrame = Util.getMillis();
        var list = visible();
        var falling = new ArrayList<>(list);
        Collections.shuffle(falling);
        float rowH = (floorBottom - floorTop - 33) / 2F;
        float cell = floorW / 4F;
        for (int i = 0; i < list.size(); i++)
        {
            var section = list.get(i);
            int inRow = Math.min(4, list.size() - (i / 4) * 4);
            float x = floorLeft + (4 - inRow) * cell / 2 + (i % 4 + .5F) * cell;
            float y = floorTop + (i / 4 + .5F) * rowH - 8;
            spots.put(section, new Spot(x, y));
            int order = falling.indexOf(section);
            var b = new Body();
            b.x = floorLeft + (order + .5F) * floorW / list.size();
            b.y = floorTop - 25 - order * 4;
            b.delay = .18 + order * .10;
            b.vx = (order % 2 == 0 ? 1 : -1) * 18;
            b.angle = (order % 2 == 0 ? 1 : -1) * 35;
            b.spin = (order % 2 == 0 ? -1 : 1) * 65;
            bodies.put(section, b);
        }
    }

    private void rebuild()
    {
        clearWidgets();
        if (reading == null)
        {
            var arrange = addRenderableWidget(Button.builder(Component.translatable("toybox.arrange"), b ->
            {
                dragging = null;
                placed = ToyboxSection.allMask();
                PacketDistributor.sendToServer(new ToyboxNetwork.Arrange(token));
                rebuild();
                sound();
            }).bounds(floorLeft, top + panelH - 24, Math.min(112, floorW / 3), 20).build());
            arrange.active = placed != ToyboxSection.allMask();
            int doneWidth = Math.min(68, floorW / 4);
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(floorLeft + floorW - doneWidth, top + panelH - 24, doneWidth, 20).build());
            int pages = (ToyboxSection.values().length + PER_PAGE - 1) / PER_PAGE;
            if (pages > 1)
            {
                var previous = addRenderableWidget(Button.builder(Component.literal("<"), b ->
                {
                    boxPage--;
                    layout();
                    rebuild();
                }).bounds(left + panelW / 2 - 36, top + panelH - 24, 20, 20).build());
                previous.active = boxPage > 0;
                var next = addRenderableWidget(Button.builder(Component.literal(">"), b ->
                {
                    boxPage++;
                    layout();
                    rebuild();
                }).bounds(left + panelW / 2 + 16, top + panelH - 24, 20, 20).build());
                next.active = boxPage + 1 < pages;
            }
            for (var section : visible())
            {
                var spot = spots.get(section);
                var button = new Slot((int) (spot.x - 35), (int) (spot.y - toySize / 2), 70, (int) toySize + 22,
                        section);
                button.active = done(section);
                addRenderableWidget(button);
            }
        }
        else
        {
            addRenderableWidget(Button.builder(Component.translatable("toybox.back"), b ->
            {
                reading = null;
                scroll = 0;
                rebuild();
            }).bounds(left + 10, top + 10, 62, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(left + panelW - 62, top + 10, 52, 18).build());
            var previous = addRenderableWidget(Button.builder(Component.literal("<"), b ->
            {
                card--;
                scroll = 0;
                rebuild();
            }).bounds(left + panelW / 2 - 56, top + panelH - 28, 22, 20).build());
            previous.active = card > 0;
            var next = addRenderableWidget(Button.builder(Component.literal(">"), b ->
            {
                card++;
                scroll = 0;
                rebuild();
            }).bounds(left + panelW / 2 + 34, top + panelH - 28, 22, 20).build());
            next.active = card + 1 < reading.pages().size();
        }
    }

    private final class Slot extends AbstractButton
    {

        final ToyboxSection section;

        Slot(int x, int y, int w, int h, ToyboxSection section)
        {
            super(x, y, w, h, section.title());
            this.section = section;
        }

        @Override
        public void onPress()
        {
            reading = section;
            card = scroll = 0;
            rebuild();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float dt)
        {
            if (active && isHoveredOrFocused() && dragging == null)
            {
                g.renderOutline(getX() - 2, getY() - 2, width + 4, height + 4, 0x9F614426);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out)
        {
            defaultButtonNarrationText(out);
        }
    }

    @Override
    public void tick()
    {
        if (minecraft.player == null || minecraft.level == null || !Feature.TOYBOX.isEnabled()
                || !(minecraft.player.getMainHandItem().getItem() instanceof ToyboxItem
                        || minecraft.player.getOffhandItem().getItem() instanceof ToyboxItem))
        {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick)
    {
        renderBackground(g, mx, my, partialTick);
        hovered = ItemStack.EMPTY;
        if (reading == null)
        {
            advanceToys();
        }
        else
        {
            lastFrame = Util.getMillis();
        }
        if (reading == null)
        {
            board(g, mx, my);
        }
        else
        {
            article(g, mx, my);
        }
        for (var widget : renderables)
        {
            widget.render(g, mx, my, partialTick);
        }
        if (!hovered.isEmpty())
        {
            g.renderTooltip(font, hovered, mx, my);
        }
        else if (reading == null && dragging == null)
        {
            for (var section : visible())
            {
                if (done(section))
                {
                    continue;
                }
                var b = bodies.get(section);
                var s = spots.get(section);
                if (distance(mx, my, b.x, b.y) < looseSize / 2 + 5)
                {
                    g.renderTooltip(font, section.title(), mx, my);
                    break;
                }
                if (distance(mx, my, s.x, s.y) < toySize / 2 + 3)
                {
                    g.renderTooltip(font, Component.translatable("toybox.drop_here", section.title()), mx, my);
                    break;
                }
            }
        }
    }

    private void board(GuiGraphics g, int mx, int my)
    {
        ToyboxArt.box(g, left, top, panelW, panelH);
        centered(g, title, left + panelW / 2, top + 9, INK);
        centered(g, Component.translatable(placed == ToyboxSection.allMask() ? "toybox.ready" : "toybox.instructions"),
                left + panelW / 2, top + 25, INK);
        double elapsed = (Util.getMillis() - started) / 1000.0;
        g.enableScissor(floorLeft - 2, floorTop - 8, floorLeft + floorW + 2, floorBottom + 2);
        for (var section : visible())
        {
            var s = spots.get(section);
            if (!done(section))
            {
                ToyboxIcons.outline(g, section, ghosts.get(section), s.x, s.y, toySize);
                if (dragging == section)
                {
                    g.renderOutline((int) (s.x - toySize / 2 - 4), (int) (s.y - toySize / 2 - 4), (int) toySize + 8,
                            (int) toySize + 8, 0xFF98702A);
                }
            }
            else
            {
                ToyboxIcons.toy(g, section, icons.get(section), s.x, s.y, toySize, 0);
                var lines = font.split(section.title(), Math.max(48, floorW / 4 - 8));
                for (int i = 0; i < Math.min(2, lines.size()); i++)
                {
                    centered(g, lines.get(i), (int) s.x, (int) (s.y + toySize / 2 + 3 + i * 9), INK);
                }
            }
        }
        for (var section : visible())
        {
            if (!done(section))
            {
                var b = bodies.get(section);
                if (elapsed >= b.delay || dragging == section)
                {
                    g.fill((int) b.x - 10, (int) b.y + (int) looseSize / 2, (int) b.x + 10,
                            (int) b.y + (int) looseSize / 2 + 2, 0x2350381D);
                    ToyboxIcons.toy(g, section, icons.get(section), b.x, b.y, looseSize, b.angle);
                }
            }
        }
        g.disableScissor();
        centered(g, Component.translatable("toybox.count", Integer.bitCount(placed), ToyboxSection.values().length),
                left + panelW / 2, top + panelH - 18, INK);
    }

    private void article(GuiGraphics g, int mx, int my)
    {
        ToyboxArt.guide(g, left, top, panelW, panelH);
        String id = reading.pages().get(card);
        var page = ToyboxPages.ALL.get(id);
        var heading = Component.translatable("toybox.page." + id + ".title");
        centered(g, heading, left + panelW / 2, top + 13, INK);
        centered(g, reading.title(), left + panelW / 2, top + 32, SECONDARY_INK);
        var pageIcons = page.icons();
        for (int i = 0; i < pageIcons.size(); i++)
        {
            float x = left + panelW / 2F + (i - (pageIcons.size() - 1) / 2F) * 32;
            ToyboxIcons.toy(g, pageIcons.get(i), x, top + 59, 26, 0);
            if (distance(mx, my, x, top + 59) < 14)
            {
                hovered = pageIcons.get(i);
            }
        }
        bodyTop = top + 82;
        // Keep the viewport and scroll range aligned to whole text lines.
        bodyBottom = bodyTop + Math.max(font.lineHeight, (panelH - 122) / font.lineHeight * font.lineHeight);
        bodyRight = left + panelW - (page.recipe() != null ? 135 : 24);
        int textLeft = left + 22;
        var lines = font.split(Component.translatable("toybox.page." + id + ".body"),
                Math.max(60, bodyRight - textLeft));
        textMax = Math.max(0, lines.size() * font.lineHeight - (bodyBottom - bodyTop));
        scroll = Math.clamp(scroll, 0, textMax);
        g.enableScissor(textLeft, bodyTop, bodyRight + 1, bodyBottom);
        for (int i = 0; i < lines.size(); i++)
        {
            g.drawString(font, lines.get(i), textLeft, bodyTop + i * font.lineHeight - scroll, INK, false);
        }
        g.disableScissor();
        if (textMax > 0)
        {
            int range = bodyBottom - bodyTop;
            g.fill(bodyRight + 4, bodyTop, bodyRight + 6, bodyBottom, 0x306C4C2B);
            int y = bodyTop + (range - 14) * scroll / textMax;
            g.fill(bodyRight + 3, y, bodyRight + 7, y + 14, 0xFF9C7D55);
        }
        if (page.recipe() != null)
        {
            recipe(g, page.recipe(), left + panelW - 119, bodyTop + 18, mx, my);
        }
        if ((page.feature() != null && !page.feature().isEnabled()) || !reading.enabled())
        {
            centered(g, Component.translatable("toybox.disabled"), left + panelW / 2, top + panelH - 41, 0xFF833222);
        }
        centered(g, Component.literal((card + 1) + " / " + reading.pages().size()), left + panelW / 2,
                top + panelH - 21, SECONDARY_INK);
    }

    private void recipe(GuiGraphics g, String id, int x, int y, int mx, int my)
    {
        var found = minecraft.level.getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath("chickensrandomthings", id));
        if (found.isEmpty() || !(found.get().value() instanceof CraftingRecipe recipe))
        {
            var lines = font.split(Component.translatable("toybox.no_recipe"), 104);
            for (int i = 0; i < lines.size(); i++)
            {
                g.drawString(font, lines.get(i), x, y + i * font.lineHeight, SECONDARY_INK, false);
            }
            return;
        }
        g.drawString(font, Component.translatable("toybox.crafting"), x, y - 14, SECONDARY_INK, false);
        int w = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        var ingredients = recipe.getIngredients();
        for (int i = 0; i < 9; i++)
        {
            int sx = x + i % 3 * 18;
            int sy = y + i / 3 * 18;
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFDCCAA7);
            int column = i % 3;
            int row = i / 3;
            int index = row * w + column;
            if (column >= w || index >= ingredients.size())
            {
                continue;
            }
            var choices = ingredients.get(index).getItems();
            if (choices.length == 0)
            {
                continue;
            }
            var stack = choices[(int) (Util.getMillis() / 1600 % choices.length)];
            g.renderItem(stack, sx + 1, sy + 1);
            if (mx >= sx && mx < sx + 17 && my >= sy && my < sy + 17)
            {
                hovered = stack;
            }
        }
        g.drawString(font, Component.literal(">"), x + 58, y + 21, SECONDARY_INK, false);
        var result = recipe.getResultItem(minecraft.level.registryAccess());
        g.renderItem(result, x + 72, y + 18);
        g.renderItemDecorations(font, result, x + 72, y + 18);
        if (mx >= x + 71 && mx < x + 90 && my >= y + 17 && my < y + 35)
        {
            hovered = result;
        }
    }

    private void centered(GuiGraphics g, FormattedCharSequence line, int x, int y, int color)
    {
        g.drawString(font, line, x - font.width(line) / 2, y, color, false);
    }

    private void centered(GuiGraphics g, Component line, int x, int y, int color)
    {
        g.drawString(font, line, x - font.width(line) / 2, y, color, false);
    }

    private static double distance(double x, double y, double a, double b)
    {
        return Math.hypot(x - a, y - b);
    }

    private float radius()
    {
        return looseSize / 2;
    }

    private void advanceToys()
    {
        long now = Util.getMillis();
        float dt = (now - lastFrame) / 1000F;
        lastFrame = now;
        double elapsed = (now - started) / 1000.0;
        var active = new ArrayList<Body>();
        for (var section : visible())
        {
            if (!done(section) && (elapsed >= bodies.get(section).delay || section == dragging))
            {
                active.add(bodies.get(section));
            }
        }
        ToyboxPhysics.advance(active, dragging == null ? null : bodies.get(dragging), dragTargetX, dragTargetY, dt,
                radius(), new ToyboxPhysics.Bounds(floorLeft, floorTop, floorLeft + floorW, floorBottom));
    }

    private void trackPointer(double x, double y)
    {
        long now = Util.getMillis();
        float dx = (float) x - pointerX;
        float dy = (float) y - pointerY;
        if (dx != 0 || dy != 0)
        {
            float seconds = Math.max(.006F, (now - lastDragSample) / 1000F);
            flickVX = flickVX * .25F + dx / seconds * .75F;
            flickVY = flickVY * .25F + dy / seconds * .75F;
            float speed = (float) Math.hypot(flickVX, flickVY);
            if (speed > ToyboxPhysics.MAX_SPEED)
            {
                flickVX *= ToyboxPhysics.MAX_SPEED / speed;
                flickVY *= ToyboxPhysics.MAX_SPEED / speed;
            }
            lastMotion = lastDragSample = now;
            pointerX = (float) x;
            pointerY = (float) y;
        }
        dragTargetX = Math.clamp((float) x + grabX, floorLeft + radius(), floorLeft + floorW - radius());
        dragTargetY = Math.clamp((float) y + grabY, floorTop + radius(), floorBottom - radius());
    }

    private void dropHeld(boolean toss)
    {
        if (dragging == null)
        {
            return;
        }
        var b = bodies.get(dragging);
        b.x = dragTargetX;
        b.y = dragTargetY;
        b.entered = true;
        float fresh = toss ? Math.clamp(1 - (Util.getMillis() - lastMotion) / 120F, 0, 1) : 0;
        b.vx = flickVX * fresh;
        b.vy = flickVY * fresh;
        b.spin = Math.clamp(b.vx * .5F + b.vy * .15F, -500, 500);
        ToyboxPhysics.limit(b);
        dragging = null;
    }

    private void sound()
    {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
    }

    private void place(ToyboxSection section)
    {
        placed |= section.bit();
        dragging = null;
        PacketDistributor.sendToServer(new ToyboxNetwork.Place(token, section.id()));
        sound();
        rebuild();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button)
    {
        if (reading == null && button == 0)
        {
            if (dragging != null)
            {
                trackPointer(x, y);
                var s = spots.get(dragging);
                if (distance(x, y, s.x, s.y) < toySize / 2 + 10)
                {
                    place(dragging);
                }
                else
                {
                    dropHeld(true);
                }
                return true;
            }
            var list = visible();
            for (int i = list.size() - 1; i >= 0; i--)
            {
                var section = list.get(i);
                var b = bodies.get(section);
                if (!done(section) && distance(x, y, b.x, b.y) < looseSize / 2 + 5 && b.y >= floorTop - 8)
                {
                    dragging = section;
                    pressX = pointerX = (float) x;
                    pressY = pointerY = (float) y;
                    moved = false;
                    grabX = b.x - (float) x;
                    grabY = b.y - (float) y;
                    dragTargetX = b.x;
                    dragTargetY = b.y;
                    flickVX = flickVY = 0;
                    lastDragSample = lastMotion = Util.getMillis();
                    return true;
                }
            }
        }
        if (button == 1 && dragging != null)
        {
            dropHeld(false);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy)
    {
        if (dragging != null)
        {
            trackPointer(x, y);
            moved |= distance(x, y, pressX, pressY) > 3;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public void mouseMoved(double x, double y)
    {
        if (dragging != null)
        {
            trackPointer(x, y);
        }
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button)
    {
        if (dragging != null && button == 0 && moved)
        {
            trackPointer(x, y);
            var s = spots.get(dragging);
            if (distance(x, y, s.x, s.y) < toySize / 2 + 10)
            {
                place(dragging);
            }
            else
            {
                dropHeld(true);
            }
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy)
    {
        if (reading != null)
        {
            scroll = Math.clamp(scroll - (int) (dy * 27), 0, textMax);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods)
    {
        if (key == 256 && dragging != null)
        {
            dropHeld(false);
            return true;
        }
        if (reading != null && key == 256)
        {
            reading = null;
            scroll = 0;
            rebuild();
            return true;
        }
        if (reading != null && (key == 262 || key == 263))
        {
            card = Math.clamp(card + (key == 262 ? 1 : -1), 0, reading.pages().size() - 1);
            scroll = 0;
            rebuild();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
