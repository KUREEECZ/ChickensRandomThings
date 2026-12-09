package com.chicken.randomthings.client.emitter;

import com.chicken.randomthings.emitter.EmitterSettings;
import com.chicken.randomthings.mixin.client.EmitterCameraAccessor;
import com.chicken.randomthings.mixin.client.EmitterEngineAccessor;
import com.chicken.randomthings.mixin.client.EmitterQuadAccessor;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Private particle queues and render targets; previews never enter the world's
 * particle engine.
 */
public final class ParticlePreview implements AutoCloseable
{

    private record Sample(Particle particle, ManagedParticle controls)
    {
    }

    private final List<Sample> samples = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final EmitterSettings settings;
    private final ResourceLocation id;
    private final Camera camera = new Camera();
    private TextureTarget target;
    private int age;
    private long lastRender;
    private String problem = "";
    private String behavior = "";
    private boolean representative;
    private double cameraDistance = -1;
    private final boolean selected;

    public ParticlePreview(ResourceLocation id, EmitterSettings settings, boolean selected)
    {
        this.id = id;
        this.settings = settings;
        this.selected = selected;
    }

    public void tick()
    {
        age++;
        EmitterParticles.preview(() ->
        {
            samples.removeIf(sample ->
            {
                try
                {
                    sample.controls.before(sample.particle);
                    sample.particle.tick();
                    sample.controls.after(sample.particle);
                }
                catch (RuntimeException exception)
                {
                    sample.particle.remove();
                    problem = "Native preview could not tick.";
                }
                ParticleAccess p = (ParticleAccess) sample.particle;
                if (sample.controls.lifetime > 100 && age % 100 == 0)
                {
                    sample.particle.remove();
                }
                return !sample.particle.isAlive();
            });
            int interval = selected ? Math.max(2, settings.integer("interval")) : 10;
            int maximum = selected ? 12 : 3;
            if (samples.size() < maximum && (samples.isEmpty() || age % interval == 0))
            {
                int count = selected ? Math.min(settings.integer("count"), maximum - samples.size()) : 1;
                for (int i = 0; i < count; i++)
                {
                    spawn();
                }
            }
            return null;
        });
    }

    private void spawn()
    {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || !problem.isEmpty())
        {
            return;
        }
        try
        {
            var options = settings.particle(client.level.registryAccess());
            Vec3 anchor = client.player.position().add(0, 2, 0);
            Vec3 spawn = anchor.add(selected ? EmitterParticles.offset(settings, random).scale(.5) : Vec3.ZERO);
            Vec3 velocity = selected ? EmitterParticles.velocity(settings, random) : new Vec3(0, .01, 0);
            var engine = (EmitterEngineAccessor) client.particleEngine;
            Particle particle = engine.emitter$make(options, spawn.x, spawn.y, spawn.z, velocity.x, velocity.y,
                    velocity.z);
            if (particle == null)
            {
                problem = "No particle provider is available on this client.";
                return;
            }
            if (particle.getRenderType() == ParticleRenderType.NO_RENDER)
            {
                particle.remove();
                if (!id.getNamespace().equals("minecraft") || !List
                        .of("explosion_emitter", "gust_emitter_large", "gust_emitter_small").contains(id.getPath()))
                {
                    problem = "Effect spawner: no direct tile image. Its child effect runs in the world.";
                    return;
                }
                String path = id.getPath().equals("gust_emitter_small") ? "small_gust"
                        : id.getPath().contains("gust") ? "gust" : "explosion";
                var fallback = new EmitterSettings(
                        optionsTag(ParticleCatalog.defaults(ResourceLocation.withDefaultNamespace(path))));
                particle = engine.emitter$make(fallback.particle(client.level.registryAccess()), spawn.x, spawn.y,
                        spawn.z, velocity.x, velocity.y, velocity.z);
                representative = true;
            }
            if (particle == null)
            {
                return;
            }
            behavior = EmitterParticles.standardRenderer(particle)
                    ? "Sprite: size, color and opacity controls supported."
                    : "Custom renderer: size, tint or opacity may be ignored.";
            if (particle.getClass().getMethod("tick").getDeclaringClass() != Particle.class)
            {
                behavior += " Native animation can change appearance or end the particle early.";
            }
            if (settings.flag("motion"))
            {
                particle.setParticleSpeed(velocity.x, velocity.y, velocity.z);
            }
            if (cameraDistance < 0)
            {
                cameraDistance = particle instanceof EmitterQuadAccessor quad
                        ? Math.max(.15, Math.min(8, quad.emitter$getQuadSize() * 12))
                        : 3;
            }
            samples.add(new Sample(particle, new ManagedParticle(particle, settings, null, age, random)));
            ((EmitterCameraAccessor) camera).emitter$rotation(0, 0);
            ((EmitterCameraAccessor) camera).emitter$position(anchor.x, anchor.y + .15, anchor.z - cameraDistance);
        }
        catch (Exception exception)
        {
            problem = "Needs valid particle options (Block tab). " + brief(exception.getMessage());
        }
    }

    private static CompoundTag optionsTag(String json)
    {
        var tag = EmitterSettings.DEFAULT.save();
        tag.putString("particle", json);
        return tag;
    }

    private static String brief(String text)
    {
        return text == null ? "" : text.substring(0, Math.min(140, text.length()));
    }

    public List<String> notes()
    {
        var lines = new ArrayList<String>();
        if (!problem.isEmpty())
        {
            lines.add(problem);
        }
        if (!behavior.isEmpty())
        {
            lines.add(behavior);
        }
        if (representative)
        {
            lines.add("Effect spawner: tile shows a representative particle; world emission uses the real effect.");
        }
        lines.add("Emitter motion replaces movement; native animation and early-removal rules can still apply.");
        return lines;
    }

    public boolean available()
    {
        return problem.isEmpty();
    }

    public void draw(GuiGraphics graphics, int x, int y, int width, int height, boolean refresh)
    {
        if (target == null)
        {
            target = new TextureTarget(128, 80, true, Minecraft.ON_OSX);
            target.setClearColor(.035F, .05F, .075F, 1);
            refresh = true;
        }
        if (refresh && System.nanoTime() - lastRender > 70_000_000L)
        {
            lastRender = System.nanoTime();
            renderTarget(graphics);
        }
        graphics.flush();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableDepthTest();
        var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        var pose = graphics.pose().last().pose();
        vertices.addVertex(pose, x, y, 0).setUv(0, 1);
        vertices.addVertex(pose, x, y + height, 0).setUv(0, 0);
        vertices.addVertex(pose, x + width, y + height, 0).setUv(1, 0);
        vertices.addVertex(pose, x + width, y, 0).setUv(1, 1);
        BufferUploader.drawWithShader(vertices.buildOrThrow());
        RenderSystem.enableDepthTest();
    }

    private void renderTarget(GuiGraphics graphics)
    {
        graphics.flush();
        var client = Minecraft.getInstance();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try
        {
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().perspective((float) Math.toRadians(45), 1.6F, .05F, 100),
                    VertexSorting.DISTANCE_TO_ORIGIN);
            modelView.identity().rotate(camera.rotation().conjugate(new Quaternionf()));
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderFogStart(10000);
            RenderSystem.setShaderFogEnd(10001);
            client.gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.enableDepthTest();
            RenderSystem.disableCull();
            EmitterParticles.preview(() ->
            {
                for (Sample sample : samples)
                {
                    var type = sample.particle.getRenderType();
                    if (type == ParticleRenderType.NO_RENDER)
                    {
                        continue;
                    }
                    RenderSystem.setShader(GameRenderer::getParticleShader);
                    var buffer = type.begin(Tesselator.getInstance(), client.getTextureManager());
                    if (buffer == null)
                    {
                        continue;
                    }
                    if (settings.flag("tint") && EmitterParticles.standardRenderer(sample.particle))
                    {
                        RenderSystem.setShader(EmitterShaders::tint);
                    }
                    if (settings.flag("opacity") && EmitterParticles.standardRenderer(sample.particle))
                    {
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                    }
                    try
                    {
                        sample.particle.render(buffer, camera, 1);
                    }
                    catch (RuntimeException exception)
                    {
                        problem = "This particle's custom renderer does not support tile previews.";
                    }
                    var mesh = buffer.build();
                    if (mesh != null)
                    {
                        BufferUploader.drawWithShader(mesh);
                    }
                }
                return null;
            });
        }
        catch (RuntimeException exception)
        {
            problem = "This particle's custom renderer does not support tile previews.";
            samples.clear();
            Tesselator.getInstance().clear();
        }
        finally
        {
            client.gameRenderer.lightTexture().turnOffLightLayer();
            client.getMainRenderTarget().bindWrite(true);
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    @Override
    public void close()
    {
        samples.clear();
        if (target != null)
        {
            target.destroyBuffers();
            target = null;
        }
    }
}
