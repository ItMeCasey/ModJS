package com.itmecasey.modjs.client;

import com.itmecasey.modjs.model.BedrockGeometry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bakes a converted Bedrock model into the game's {@link ModelPart} tree and finds the part of each bone. */
final class CustomModelBuilder {
    final ModelPart root;
    final Map<String, ModelPart> bones = new LinkedHashMap<>();

    CustomModelBuilder(BedrockGeometry.Model spec) {
        MeshDefinition mesh = new MeshDefinition();
        for (BedrockGeometry.Part part : spec.roots()) {
            add(mesh.getRoot(), part);
        }
        this.root = LayerDefinition.create(mesh, spec.textureWidth(), spec.textureHeight()).bakeRoot();
        for (Map.Entry<String, java.util.List<String>> entry : spec.paths().entrySet()) {
            ModelPart at = root;
            for (String name : entry.getValue()) {
                at = at.getChild(name);
            }
            bones.put(entry.getKey(), at);
        }
    }

    private static void add(PartDefinition parent, BedrockGeometry.Part part) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (BedrockGeometry.Box box : part.boxes) {
            cubes.texOffs(box.u(), box.v()).mirror(box.mirror())
                .addBox(box.x(), box.y(), box.z(), box.width(), box.height(), box.depth(), new CubeDeformation(box.inflate()));
        }
        PartDefinition definition = parent.addOrReplaceChild(part.name, cubes, PartPose.offsetAndRotation(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot));
        for (BedrockGeometry.Part child : part.children) {
            add(definition, child);
        }
    }
}
