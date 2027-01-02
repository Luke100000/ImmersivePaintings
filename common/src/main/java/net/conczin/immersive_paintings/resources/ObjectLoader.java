package net.conczin.immersive_paintings.resources;

import net.conczin.immersive_paintings.Main;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import owens.oobjloader.Builder;
import owens.oobjloader.Face;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ObjectLoader extends SimplePreparableReloadListener<Map<ResourceLocation, Resource>> {
    protected static final ResourceLocation ID = Main.locate("objects");

    private static final Map<ResourceLocation, List<Face>> objects = new HashMap<>();
    private static final Map<ResourceLocation, FrameGeometry> frames = new HashMap<>();

    public static List<Face> getFaces(ResourceLocation id) {
        return objects.getOrDefault(id, List.of());
    }

    public static FrameGeometry getFrame(ResourceLocation frame) {
        return frames.computeIfAbsent(frame, key -> new FrameGeometry(
                getFramePart(key, "bottom"),
                getFramePart(key, "top"),
                getFramePart(key, "right"),
                getFramePart(key, "left")));
    }

    @Override
    protected Map<ResourceLocation, Resource> prepare(ResourceManager manager, ProfilerFiller profiler) {
        return manager.listResources("objects", n -> n.getPath().endsWith(".obj"));
    }

    @Override
    protected void apply(Map<ResourceLocation, Resource> o, ResourceManager manager, ProfilerFiller profiler) {
        objects.clear();
        frames.clear();
        o.forEach((id, res) -> {
            try (InputStream stream = res.open()) {
                ArrayList<Face> faces = new Builder(new BufferedReader(new InputStreamReader(stream))).faces;
                objects.put(id, faces);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static List<Face> getFramePart(ResourceLocation frame, String part) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(frame.getNamespace(), frame.getPath() + "/" + part + ".obj");
        return getFaces(id);
    }

    public record FrameGeometry(List<Face> bottom, List<Face> top, List<Face> right, List<Face> left) {
    }
}
