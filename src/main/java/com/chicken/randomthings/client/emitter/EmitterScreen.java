package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.emitter.EmitterBlockEntity;
import com.chicken.randomthings.emitter.EmitterNetwork;
import com.chicken.randomthings.emitter.EmitterSettings;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

public final class EmitterScreen extends Screen
{

    private record Label(String text, int x, int row)
    {
    }

    private record Control(AbstractWidget widget, int row)
    {
    }

    private final BlockPos pos;
    private CompoundTag draft;
    private final Map<String, String> edits = new HashMap<>();
    private final Set<String> invalid = new HashSet<>();
    private final Map<ResourceLocation, ParticlePreview> previews = new HashMap<>();
    private List<ResourceLocation> filtered = ParticleCatalog.all();
    private final List<Label> labels = new ArrayList<>();
    private final List<Control> controls = new ArrayList<>();
    private ResourceLocation selected;
    private String query = "";
    private String status = "Hover controls for help.";
    private int tab;
    private int page;
    private int scroll;
    private int contentRows;
    private int frame;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int browserW;
    private int inspectorX;
    private int inspectorW;
    private int bodyTop;
    private int bodyBottom;
    private int columns;
    private int rows;
    private int pageSize;
    private Button apply;
    private Button previousPage;
    private Button nextPage;
    private boolean pending;
    private boolean firstInit = true;
    private boolean draggingScroll;
    private long epoch = EmitterParticles.epoch();
    private EmitterSettings cachedSettings;
    private String checkedParticle;
    private String particleError;

    public EmitterScreen(BlockPos pos, EmitterSettings settings)
    {
        super(Component.translatable("block.chickensrandomthings.particle_emitter"));
        this.pos = pos;
        draft = settings.save();
        selected = ParticleCatalog.type(settings.text("particle"));
    }

    public static void open(EmitterNetwork.Open payload)
    {
        try
        {
            Minecraft.getInstance().setScreen(
                    new EmitterScreen(payload.pos(), new EmitterSettings(TagParser.parseTag(payload.settings()))));
        }
        catch (CommandSyntaxException exception)
        {
            /* A malformed server document cannot open an editor. */
        }
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    @Override
    protected void init()
    {
        closePreviews();
        panelW = Math.min(width - 12, 740);
        panelH = Math.min(height - 12, 410);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        browserW = (int) (panelW * .44);
        inspectorX = left + browserW + 14;
        inspectorW = panelW - browserW - 26;
        bodyTop = top + 58;
        bodyBottom = top + panelH - 43;
        columns = panelW < 380 ? 2 : panelW >= 680 ? 4 : 3;
        rows = Math.max(1, Math.min(4, (bodyBottom - bodyTop) / 45));
        pageSize = columns * rows;
        if (firstInit)
        {
            page = Math.max(0, filtered.indexOf(selected)) / pageSize;
            firstInit = false;
        }
        page = Math.min(page, Math.max(0, (filtered.size() - 1) / pageSize));
        rebuild();
    }

    private void rebuild()
    {
        clearWidgets();
        labels.clear();
        controls.clear();
        EditBox search = new EditBox(font, left + 10, top + 32, browserW - 4, 18,
                Component.literal("Search particles"));
        search.setMaxLength(128);
        search.setValue(query);
        search.setHint(Component.literal("Search name or mod..."));
        search.setResponder(value ->
        {
            query = value;
            filtered = ParticleCatalog.all().stream().filter(id -> ParticleCatalog.matches(id, value)).toList();
            page = 0;
            updatePagination();
            closePreviews();
        });
        addRenderableWidget(search);
        String[] tabs = { "Emit", "Move", "Look", "Block" };
        String[] hints = { "Emission: rate, lifetime, spawn volume and offset",
                "Motion: velocity, randomness, gravity and collision", "Appearance: size, tint and opacity",
                "Block: visibility, collision, redstone and particle data" };
        for (int i = 0; i < tabs.length; i++)
        {
            int index = i;
            Button button = Button.builder(Component.literal(tabs[i]), ignored ->
            {
                tab = index;
                scroll = 0;
                rebuild();
            }).bounds(inspectorX + i * inspectorW / 4, top + 32, inspectorW / 4 - 2, 18).build();
            button.active = i != tab;
            button.setTooltip(Tooltip.create(Component.literal(hints[i])));
            addRenderableWidget(button);
        }
        int index = 0;
        if (tab == 0)
        {
            toggle("enabled", "Emission", index++);
            toggle("lifetime", "Override lifetime", index++);
            for (var field : EmitterSettings.FIELDS)
            {
                if (field.tab() == tab)
                {
                    number(field, index++);
                }
            }
            cycle("shape", "Shape", List.of("POINT", "BOX", "SPHERE", "RING"), index++);
        }
        else if (tab == 1)
        {
            toggle("motion", "Override motion", index++);
            toggle("particleCollision", "Particle collision", index++);
            for (var field : EmitterSettings.FIELDS)
            {
                if (field.tab() == tab)
                {
                    number(field, index++);
                }
            }
        }
        else if (tab == 2)
        {
            toggle("tint", "Override color", index++);
            toggle("opacity", "Override opacity", index++);
            for (var field : EmitterSettings.FIELDS)
            {
                if (field.tab() == tab)
                {
                    if (field.key().equals("alphaStart") && index % 2 != 0)
                    {
                        index++;
                    }
                    number(field, index++);
                }
            }
            color("colorStart", "Start color (hex)", index++);
            color("colorEnd", "End color (hex)", index++);
            // The preset swatches sit directly below the two color fields.
            index += 2;
        }
        else
        {
            toggle("visible", "Show block model", index++);
            toggle("solid", "Block collision", index++);
            cycle("redstone", "Redstone", List.of("ALWAYS", "POWERED", "UNPOWERED", "PULSE"), index++);
            toggle("enabled", "Emission", index++);
            labels.add(new Label("Particle options (JSON)", inspectorX, 2));
            EditBox json = new EditBox(font, inspectorX, 0, inspectorW - 6, 18,
                    Component.literal("Particle options JSON"));
            json.setMaxLength(4096);
            json.setValue(draft.getString("particle"));
            json.setResponder(value ->
            {
                draft.putString("particle", value);
                changed();
            });
            json.setTooltip(Tooltip.create(Component.literal(
                    "Extra data for block/item/dust particles and modded types. Defaults provides a starting point. Invalid data is never saved.")));
            addControl(json, 2);
            Button defaults = Button.builder(Component.literal("Particle defaults"), ignored ->
            {
                draft.putString("particle", ParticleCatalog.defaults(selected));
                changed();
                rebuild();
            }).bounds(inspectorX, 0, inspectorW - 6, 18).build();
            addControl(defaults, 3);
            index = 8;
            addControl(Button.builder(Component.literal("Copy settings"), ignored ->
            {
                minecraft.keyboardHandler.setClipboard(settings().save().toString());
                status = "Settings copied.";
            }).bounds(inspectorX, 0, controlWidth(), 18).build(), 4);
            addControl(Button.builder(Component.literal("Paste settings"), ignored ->
            {
                try
                {
                    String clipboard = minecraft.keyboardHandler.getClipboard();
                    if (clipboard.length() > 16384)
                    {
                        throw new IllegalArgumentException();
                    }
                    draft = new EmitterSettings(TagParser.parseTag(clipboard)).save();
                    selected = ParticleCatalog.type(draft.getString("particle"));
                    edits.clear();
                    invalid.clear();
                    closePreviews();
                    changed();
                    checkedParticle = null;
                    status = "Pasted draft. Apply to save.";
                    rebuild();
                }
                catch (Exception exception)
                {
                    status = "Clipboard does not contain emitter settings.";
                }
            }).bounds(inspectorX + inspectorW / 2, 0, controlWidth(), 18).build(), 4);
        }
        contentRows = tab == 3 ? 8 : (index + 1) / 2;
        previousPage = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> changePage(-1))
                .bounds(left + 10, top + panelH - 27, 24, 18).build());
        nextPage = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> changePage(1))
                .bounds(left + browserW - 18, top + panelH - 27, 24, 18).build());
        updatePagination();
        int buttonW = (inspectorW - 8) / 3;
        addRenderableWidget(Button.builder(Component.literal("Reset"), ignored ->
        {
            draft = EmitterSettings.DEFAULT.save();
            edits.clear();
            invalid.clear();
            selected = ParticleCatalog.type(draft.getString("particle"));
            cachedSettings = null;
            checkedParticle = null;
            pending = false;
            closePreviews();
            scroll = 0;
            rebuild();
        }).bounds(inspectorX, top + panelH - 27, buttonW, 18)
                .tooltip(Tooltip.create(Component.literal("Reset the draft; use Apply to save, or Close to discard.")))
                .build());
        apply = addRenderableWidget(Button.builder(Component.literal("Apply"), ignored ->
        {
            String error = validation();
            if (error != null)
            {
                status = error;
                return;
            }
            PacketDistributor.sendToServer(new EmitterNetwork.Apply(pos, settings().save().toString()));
            pending = true;
            status = "Saving...";
        }).bounds(inspectorX + buttonW + 3, top + panelH - 27, buttonW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), ignored -> onClose())
                .bounds(inspectorX + (buttonW + 3) * 2, top + panelH - 27, buttonW, 18).build());
        layoutControls();
    }

    private int controlX(int index)
    {
        return inspectorX + (index % 2) * (inspectorW / 2);
    }

    private int controlWidth()
    {
        return inspectorW / 2 - 7;
    }

    private void number(EmitterSettings.Field field, int index)
    {
        int row = index / 2;
        int x = controlX(index);
        labels.add(new Label(field.label(), x, row));
        EditBox box = new EditBox(font, x, 0, controlWidth(), 18, Component.literal(field.label()));
        box.setMaxLength(14);
        box.setValue(edits.getOrDefault(field.key(), format(draft.getDouble(field.key()))));
        box.setTooltip(Tooltip.create(Component.literal(field.label() + " | " + format(field.min()) + " to "
                + format(field.max()) + (field.integer() ? ", whole numbers" : "") + ". " + field.help())));
        box.setResponder(value ->
        {
            edits.put(field.key(), value);
            try
            {
                double parsed = Double.parseDouble(value);
                if (!Double.isFinite(parsed) || parsed < field.min() || parsed > field.max()
                        || field.integer() && parsed != Math.rint(parsed))
                {
                    throw new NumberFormatException();
                }
                draft.putDouble(field.key(), parsed);
                invalid.remove(field.key());
                box.setTextColor(0xE0E0E0);
                changed();
            }
            catch (NumberFormatException exception)
            {
                invalid.add(field.key());
                box.setTextColor(0xFF7777);
            }
        });
        addControl(box, row);
    }

    private void color(String key, String name, int index)
    {
        labels.add(new Label(name, controlX(index), index / 2));
        EditBox box = new EditBox(font, controlX(index), 0, controlWidth() - 20, 18, Component.literal(name));
        box.setMaxLength(7);
        box.setValue(edits.getOrDefault(key, draft.getString(key)));
        box.setTooltip(Tooltip.create(Component.literal(
                "Enter an RGB hex value or click a preset swatch below. The square beside this field previews the color; click it to copy the other endpoint. Enable Tint to apply.")));
        box.setResponder(value ->
        {
            edits.put(key, value);
            if (value.replace("#", "").matches("[0-9a-fA-F]{6}"))
            {
                draft.putString(key, value);
                invalid.remove(key);
                box.setTextColor(0xE0E0E0);
                changed();
            }
            else
            {
                invalid.add(key);
                box.setTextColor(0xFF7777);
            }
        });
        addControl(box, index / 2);
        String endpoint = key.equals("colorStart") ? "Start" : "End";
        var current = new ColorButton(controlX(index) + controlWidth() - 18, 18,
                endpoint + " color: copy other endpoint", () -> settings().color(key), () -> false,
                ignored -> box.setValue(draft.getString(key.equals("colorStart") ? "colorEnd" : "colorStart")));
        current.setTooltip(Tooltip.create(Component.literal("Current " + endpoint.toLowerCase(Locale.ROOT)
                + " color. Click to copy the other color for a uniform tint.")));
        addControl(current, index / 2);
        String[] names = { "White", "Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple" };
        String[] colors = { "FFFFFF", "FF4444", "FF8833", "FFDD44", "55DD77", "33CCFF", "4477FF", "BB66FF" };
        for (int i = 0; i < colors.length; i++)
        {
            String hex = colors[i];
            int rgb = Integer.parseInt(hex, 16);
            int x = controlX(index) + i * controlWidth() / colors.length;
            int end = controlX(index) + (i + 1) * controlWidth() / colors.length;
            String label = endpoint + " color preset: " + names[i];
            var swatch = new ColorButton(x, end - x - 1, label, () -> rgb,
                    () -> draft.getString(key).replace("#", "").equalsIgnoreCase(hex), ignored -> box.setValue(hex));
            swatch.setTooltip(Tooltip.create(Component.literal(label + " (#" + hex + ")")));
            addControl(swatch, index / 2 + 1);
        }
    }

    private static final class ColorButton extends Button
    {

        private final IntSupplier color;
        private final BooleanSupplier selected;

        private ColorButton(int x, int width, String label, IntSupplier color, BooleanSupplier selected,
                Button.OnPress action)
        {
            super(x, 0, width, 18, Component.literal(label), action, DEFAULT_NARRATION);
            this.color = color;
            this.selected = selected;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
        {
            int border = isHoveredOrFocused() ? 0xFFFFFFFF : selected.getAsBoolean() ? 0xFF89BFFF : 0xFF536981;
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), border);
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 0xFF000000);
            graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2,
                    0xFF000000 | color.getAsInt());
        }
    }

    private void toggle(String key, String name, int index)
    {
        String shortName = switch (key)
        {
            case "motion" -> "Custom motion";
            case "lifetime" -> "Life override";
            case "tint" -> "Tint";
            case "opacity" -> "Opacity";
            case "particleCollision" -> "Particles collide";
            case "visible" -> "Model";
            case "solid" -> "Collision";
            default -> name;
        };
        String help = switch (key)
        {
            case "motion" ->
                "ON uses the emitter's velocity, randomness, gravity and drag. OFF keeps native motion. Native animation or early-removal rules can still apply.";
            case "lifetime" ->
                "Override the particle's lifetime, in ticks. 20 ticks = 1 second. Native environment or animation rules can end some particles early.";
            case "tint" ->
                "Recolor sprites over lifetime while preserving their texture brightness and transparency. Custom renderers may ignore standard color fields.";
            case "opacity" ->
                "Apply start/end opacity over lifetime, with translucent blending for ordinary particles.";
            case "particleCollision" -> "Collide with world geometry when Custom motion is enabled.";
            case "visible" ->
                "Show or hide the emitter model. Hold an emitter item to reveal hidden models for editing.";
            case "solid" ->
                "Physical collision with the emitter. Selection stays available even when collision and model visibility are off.";
            default ->
                "Enable emission. Already spawned particles finish their lifetimes when emission is switched off.";
        };
        var button = Button
                .builder(Component.literal(shortName + ": " + (draft.getBoolean(key) ? "ON" : "OFF")), ignored ->
                {
                    draft.putBoolean(key, !draft.getBoolean(key));
                    changed();
                    rebuild();
                }).bounds(controlX(index), 0, controlWidth(), 18).build();
        button.setTooltip(Tooltip.create(Component.literal(help)));
        addControl(button, index / 2);
    }

    private void cycle(String key, String name, List<String> choices, int index)
    {
        var button = Button.builder(Component.literal(name + ": " + draft.getString(key)), ignored ->
        {
            draft.putString(key, choices.get((choices.indexOf(draft.getString(key)) + 1) % choices.size()));
            changed();
            rebuild();
        }).bounds(controlX(index), 0, controlWidth(), 18).build();
        String help = key.equals("shape")
                ? "Point spawns at the offset; Box and Sphere fill the configured volume; Ring spawns on an ellipse in the X/Z plane. Radii are in blocks."
                : "ALWAYS ignores power; POWERED and UNPOWERED follow redstone; PULSE emits once per rising edge. Burst interval applies to continuous modes.";
        button.setTooltip(Tooltip.create(Component.literal(help)));
        addControl(button, index / 2);
    }

    private void addControl(AbstractWidget widget, int row)
    {
        controls.add(new Control(addRenderableWidget(widget), row));
    }

    private void layoutControls()
    {
        int maximum = Math.max(0, contentRows * 33 - (bodyBottom - bodyTop));
        scroll = Math.max(0, Math.min(scroll, maximum));
        for (Control control : controls)
        {
            int y = bodyTop + control.row * 33 + 11 - scroll;
            control.widget.setY(y);
            control.widget.visible = y + 18 > bodyTop && y < bodyBottom;
        }
    }

    private static String format(double value)
    {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private EmitterSettings settings()
    {
        if (cachedSettings == null)
        {
            cachedSettings = new EmitterSettings(draft);
        }
        return cachedSettings;
    }

    private void changed()
    {
        cachedSettings = null;
        var preview = previews.remove(selected);
        if (preview != null)
        {
            preview.close();
        }
        pending = false;
    }

    private int pageCount()
    {
        return Math.max(1, (filtered.size() + pageSize - 1) / pageSize);
    }

    private void updatePagination()
    {
        if (previousPage != null)
        {
            previousPage.active = page > 0;
        }
        if (nextPage != null)
        {
            nextPage.active = page + 1 < pageCount();
        }
    }

    private void changePage(int delta)
    {
        int next = (int) Math.max(0, Math.min((long) page + delta, pageCount() - 1));
        if (next != page)
        {
            page = next;
            closePreviews();
        }
        updatePagination();
    }

    private List<ResourceLocation> visibleParticles()
    {
        return filtered.subList(Math.min(page * pageSize, filtered.size()),
                Math.min((page + 1) * pageSize, filtered.size()));
    }

    private ParticlePreview preview(ResourceLocation id)
    {
        return previews.computeIfAbsent(id, key ->
        {
            CompoundTag tag = key.equals(selected) ? draft.copy() : EmitterSettings.DEFAULT.save();
            if (!key.equals(selected))
            {
                tag.putString("particle", ParticleCatalog.defaults(key));
                tag.putBoolean("motion", false);
            }
            return new ParticlePreview(key, new EmitterSettings(tag), key.equals(selected));
        });
    }

    private String validation()
    {
        if (minecraft.level == null || minecraft.player == null)
        {
            return "Waiting for world...";
        }
        if (!invalid.isEmpty())
        {
            return "Fix the red fields before applying.";
        }
        if (draft.getDouble("lifeMin") > draft.getDouble("lifeMax"))
        {
            return "Lifetime min must be no greater than max.";
        }
        if (!draft.getString("particle").equals(checkedParticle))
        {
            checkedParticle = draft.getString("particle");
            particleError = null;
            try
            {
                settings().particle(minecraft.level.registryAccess());
            }
            catch (RuntimeException exception)
            {
                particleError = "Particle needs valid options. Open the Block tab to edit its JSON.";
            }
        }
        if (particleError != null)
        {
            return particleError;
        }
        if (minecraft.player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 64)
        {
            return "Move within 8 blocks to save.";
        }
        return null;
    }

    @Override
    public void tick()
    {
        if (minecraft.level == null || !(minecraft.level.getBlockEntity(pos) instanceof EmitterBlockEntity emitter))
        {
            onClose();
            return;
        }
        if (epoch != EmitterParticles.epoch())
        {
            closePreviews();
            epoch = EmitterParticles.epoch();
        }
        for (ResourceLocation id : visibleParticles())
        {
            preview(id).tick();
        }
        if (pending && emitter.settings().save().equals(settings().save()))
        {
            pending = false;
            status = "Saved. Particle limits and video particle settings still apply.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        if (minecraft.level == null || minecraft.player == null)
        {
            return;
        }
        graphics.fill(0, 0, width, height, 0xA0101520);
        graphics.fill(left, top, left + panelW, top + panelH, 0xFA151D2B);
        graphics.fill(left + 4, top + 4, left + panelW - 4, top + 27, 0xFF24354C);
        graphics.drawString(font, title, left + 10, top + 11, 0xF1F5FF, false);
        graphics.drawString(font, font.plainSubstrByWidth(ParticleCatalog.name(selected).getString(), inspectorW),
                inspectorX, top + 11, 0x89BFFF, false);
        frame++;
        int tileW = (browserW - 2) / columns;
        int tileH = (bodyBottom - bodyTop) / rows;
        ResourceLocation hovered = null;
        var visible = visibleParticles();
        for (int i = 0; i < visible.size(); i++)
        {
            var id = visible.get(i);
            int x = left + 10 + i % columns * tileW;
            int y = bodyTop + i / columns * tileH;
            boolean hover = mouseX >= x && mouseX < x + tileW - 3 && mouseY >= y && mouseY < y + tileH - 3;
            graphics.fill(x - 1, y - 1, x + tileW - 2, y + tileH - 2,
                    id.equals(selected) ? 0xFF65BAFF : hover ? 0xFF536981 : 0xFF2C394B);
            preview(id).draw(graphics, x + 1, y + 1, tileW - 6, tileH - 17, id.equals(selected) || i % 4 == frame % 4);
            graphics.drawString(font, font.plainSubstrByWidth(ParticleCatalog.name(id).getString(), tileW - 6), x + 2,
                    y + tileH - 13, preview(id).available() ? 0xE1E9F5 : 0xFFBB77, false);
            if (hover)
            {
                hovered = id;
            }
        }
        graphics.enableScissor(inspectorX, bodyTop, inspectorX + inspectorW, bodyBottom);
        for (Label label : labels)
        {
            graphics.drawString(font,
                    font.plainSubstrByWidth(label.text,
                            label.x == inspectorX && tab == 3 ? inspectorW - 6 : controlWidth()),
                    label.x, bodyTop + label.row * 33 - scroll, 0xAFC3D9, false);
        }
        if (tab == 3)
        {
            graphics.drawWordWrap(font, Component.literal(
                    "Extra particle options use the same JSON fields as /particle. Defaults supplies vanilla block, item, dust and other required data. Custom modded types may need extra fields."),
                    inspectorX, bodyTop + 5 * 33 - scroll, inspectorW - 7, 0xAFC3D9);
        }
        for (Control control : controls)
        {
            control.widget.render(graphics, mouseY >= bodyTop && mouseY < bodyBottom ? mouseX : -1,
                    mouseY >= bodyTop && mouseY < bodyBottom ? mouseY : -1, partialTick);
        }
        graphics.disableScissor();
        if (contentRows * 33 > bodyBottom - bodyTop)
        {
            int viewport = bodyBottom - bodyTop;
            int total = contentRows * 33;
            int thumb = Math.max(12, viewport * viewport / total);
            int thumbY = bodyTop + scroll * (viewport - thumb) / (total - viewport);
            graphics.fill(inspectorX + inspectorW - 4, bodyTop, inspectorX + inspectorW, bodyBottom, 0xFF293A50);
            graphics.fill(inspectorX + inspectorW - 4, thumbY, inspectorX + inspectorW, thumbY + thumb, 0xFF80B9E6);
        }
        String error = validation();
        apply.active = error == null;
        graphics.drawString(font, font.plainSubstrByWidth(error == null ? status : error, inspectorW), inspectorX,
                top + panelH - 39, error == null ? 0x95AECA : 0xFF9977, false);
        String pages = (page + 1) + "/" + pageCount();
        graphics.drawCenteredString(font, pages, left + browserW / 2 + 8, top + panelH - 22, 0xCCDDEE);
        for (var widget : children())
        {
            if (widget instanceof Renderable renderable
                    && controls.stream().noneMatch(control -> control.widget == widget))
            {
                renderable.render(graphics, mouseX, mouseY, partialTick);
            }
        }
        if (hovered != null)
        {
            // GuiGraphics accepts wrapped sequences directly, retaining readable tooltips
            // on small GUI scales.
            var lines = new ArrayList<FormattedCharSequence>();
            lines.addAll(font.split(ParticleCatalog.name(hovered), Math.min(280, width - 25)));
            lines.addAll(font.split(Component.literal(hovered.toString()).withStyle(ChatFormatting.GRAY),
                    Math.min(280, width - 25)));
            for (String note : preview(hovered).notes())
            {
                lines.addAll(font.split(Component.literal(note), Math.min(280, width - 25)));
            }
            graphics.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (button == 0 && mouseX >= inspectorX + inspectorW - 6 && mouseX < inspectorX + inspectorW
                && mouseY >= bodyTop && mouseY < bodyBottom && contentRows * 33 > bodyBottom - bodyTop)
        {
            draggingScroll = true;
            scrollTo(mouseY);
            return true;
        }
        if (button == 0 && mouseX >= left + 10 && mouseX < left + browserW + 8 && mouseY >= bodyTop
                && mouseY < bodyBottom)
        {
            int tileW = (browserW - 2) / columns;
            int tileH = (bodyBottom - bodyTop) / rows;
            int index = (int) (mouseX - left - 10) / tileW + (int) (mouseY - bodyTop) / tileH * columns;
            var visible = visibleParticles();
            if (index >= 0 && index < visible.size())
            {
                closePreviews();
                selected = visible.get(index);
                draft.putString("particle", ParticleCatalog.defaults(selected));
                changed();
                rebuild();
                return true;
            }
        }
        if (mouseY < bodyTop || mouseY >= bodyBottom)
        {
            controls.forEach(control -> control.widget.visible = false);
            boolean result = super.mouseClicked(mouseX, mouseY, button);
            layoutControls();
            return result;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void scrollTo(double mouseY)
    {
        int viewport = bodyBottom - bodyTop;
        int total = contentRows * 33;
        int thumb = Math.max(12, viewport * viewport / total);
        scroll = (int) ((mouseY - bodyTop - thumb / 2.0) / Math.max(1, viewport - thumb)
                * Math.max(0, total - viewport));
        layoutControls();
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy)
    {
        if (draggingScroll && button == 0)
        {
            scrollTo(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button)
    {
        draggingScroll = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical)
    {
        if (x >= inspectorX && y >= bodyTop && y < bodyBottom)
        {
            scroll -= (int) (vertical * 22);
            layoutControls();
            return true;
        }
        if (x >= left + 10 && x < left + browserW + 8 && y >= bodyTop && y < bodyBottom && vertical != 0)
        {
            changePage(vertical < 0 ? 1 : -1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private void closePreviews()
    {
        previews.values().forEach(ParticlePreview::close);
        previews.clear();
    }

    @Override
    public void removed()
    {
        closePreviews();
    }

    public static void acknowledge(EmitterNetwork.Result payload)
    {
        if (Minecraft.getInstance().screen instanceof EmitterScreen editor && editor.pos.equals(payload.pos())
                && editor.pending)
        {
            editor.pending = false;
            editor.status = payload.message();
        }
    }
}
