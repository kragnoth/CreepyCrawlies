/*
 * Model geometry (box sizes, pivots and texture offsets) for the Gammaroach and the Gloomoth is
 * ported from Alex's Caves by AlexModGuy, https://github.com/AlexModGuy/AlexsCaves, which is
 * licensed under the GNU Lesser General Public License. This file is therefore distributed under
 * the LGPL as well. The animation code is original. No Alex's Caves textures are bundled: they are
 * loaded from the installed Alex's Caves mod at runtime, and these models are only used when it
 * is present.
 */
package com.kragnoth.creepycrawlies;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;

public final class AlexsCavesModels {
    public static final String MODID = "alexscaves";
    public static final Identifier GAMMAROACH = Identifier.fromNamespaceAndPath(MODID, "textures/entity/gammaroach.png");
    public static final Identifier GAMMAROACH_EYES = Identifier.fromNamespaceAndPath(MODID, "textures/entity/gammaroach_eyes.png");
    public static final Identifier GLOOMOTH = Identifier.fromNamespaceAndPath(MODID, "textures/entity/gloomoth.png");
    public static final Identifier GLOOMOTH_EYESPOTS = Identifier.fromNamespaceAndPath(MODID, "textures/entity/gloomoth_eyespots.png");

    private static Boolean loaded;
    private static Roach roach;
    private static Moth moth;

    private AlexsCavesModels() {}

    /** True when Alex's Caves is installed. */
    public static boolean installed() {
        if (loaded == null) loaded = ModList.get().isLoaded(MODID);
        return loaded;
    }

    /** True when Alex's Caves is installed and its bugs are enabled in the config. */
    public static boolean available() {
        return installed() && CrawlerConfig.ALEXS_CAVES.get();
    }

    private static float r(float deg) {
        return deg * Mth.DEG_TO_RAD;
    }

    // ------------------------------------------------------------------ gammaroach

    public static final class Roach {
        final ModelPart root, body, head, lAnt, rAnt, mTail, lTail, rTail;
        final ModelPart[] legs = new ModelPart[6]; // l1 l2 l3 r1 r2 r3
        final float[] legBaseY = new float[6];

        Roach(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            ModelPart carapace = body.getChild("carapace");
            head = carapace.getChild("head");
            lAnt = head.getChild("lantennae");
            rAnt = head.getChild("rantennae");
            mTail = body.getChild("mtail");
            lTail = body.getChild("ltail");
            rTail = body.getChild("rtail");
            String[] names = {"lleg", "lleg2", "lleg3", "rleg", "rleg2", "rleg3"};
            for (int i = 0; i < 6; i++) {
                legs[i] = body.getChild(names[i]);
                legBaseY[i] = legs[i].yRot;
            }
        }

        /** Tripod gait driven by distance; antennae and tail wave with time. */
        void animate(float walkPhase, float moving, float time) {
            root.getAllParts().forEach(ModelPart::resetPose);
            for (int i = 0; i < 6; i++) {
                int side = i < 3 ? 1 : -1;
                int group = ((i % 3) + (side > 0 ? 0 : 1)) & 1;
                float p = walkPhase * 1.4f + group * Mth.PI;
                legs[i].yRot = legBaseY[i] + Mth.sin(p) * 0.45f * moving * side;
                legs[i].zRot = Math.max(0f, Mth.cos(p)) * 0.35f * moving * -side;
            }
            body.y += Math.abs(Mth.sin(walkPhase * 1.4f)) * -0.4f * moving;
            head.xRot = Mth.sin(time * 0.1f) * 0.08f;
            lAnt.xRot = r(-20f) + Mth.sin(time * 0.17f + 1f) * 0.18f;
            rAnt.xRot = r(-20f) + Mth.sin(time * 0.17f + 2.2f) * 0.18f;
            lAnt.zRot = r(-12f) + Mth.sin(time * 0.11f) * 0.12f;
            rAnt.zRot = r(12f) - Mth.sin(time * 0.13f) * 0.12f;
            mTail.xRot = Mth.sin(time * 0.1f + 2f) * 0.06f;
            lTail.yRot = Mth.sin(time * 0.1f + 3f) * 0.06f;
            rTail.yRot = -Mth.sin(time * 0.1f + 3f) * 0.06f;
        }
    }

    public static Roach roach() {
        if (roach == null) roach = new Roach(roachLayer().bakeRoot());
        return roach;
    }

    private static LayerDefinition roachLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(33, 22).addBox(0f, -6.5f, 2f, 0f, 5f, 11f)
                        .texOffs(0, 0).addBox(-5f, -2.5f, -6f, 10f, 5f, 19f),
                PartPose.offset(0f, 14.5f, 0f));
        body.addOrReplaceChild("bodyThing2", CubeListBuilder.create().mirror()
                        .texOffs(22, 36).addBox(0f, -4f, -5.5f, 0f, 5f, 11f),
                PartPose.offsetAndRotation(-5f, -2.5f, 7.5f, 0f, 0f, -0.7854f));
        body.addOrReplaceChild("bodyThing", CubeListBuilder.create()
                        .texOffs(22, 36).addBox(0f, -4f, -5.5f, 0f, 5f, 11f),
                PartPose.offsetAndRotation(5f, -2.5f, 7.5f, 0f, 0f, 0.7854f));
        body.addOrReplaceChild("ltail", CubeListBuilder.create()
                        .texOffs(39, 24).addBox(-3.5f, 0f, 0f, 8f, 0f, 4f),
                PartPose.offset(3.5f, 1.5f, 13f));
        body.addOrReplaceChild("rtail", CubeListBuilder.create().mirror()
                        .texOffs(39, 24).addBox(-4.5f, 0f, 0f, 8f, 0f, 4f),
                PartPose.offset(-3.5f, 1.5f, 13f));
        body.addOrReplaceChild("mtail", CubeListBuilder.create()
                        .texOffs(30, 7).addBox(-3f, 0f, 0f, 6f, 0f, 9f),
                PartPose.offset(0f, 0.5f, 13f));
        PartDefinition carapace = body.addOrReplaceChild("carapace", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(0f, -4f, -2.5f, 0f, 5f, 11f)
                        .texOffs(0, 33).addBox(-6f, -1f, -0.5f, 12f, 5f, 9f)
                        .texOffs(6, 8).addBox(4f, -3f, -0.5f, 2f, 2f, 2f)
                        .texOffs(0, 6).addBox(-6f, -3f, -0.5f, 2f, 2f, 2f),
                PartPose.offset(0f, -2.5f, -6f));
        PartDefinition head = carapace.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(42, 38).addBox(-3.5f, -1.5f, -4f, 7f, 4f, 4f)
                        .texOffs(0, 0).addBox(-3f, 0f, -3.5f, 6f, 3f, 3f),
                PartPose.offset(0f, 2f, 0.5f));
        PartDefinition lAnt = head.addOrReplaceChild("lantennae", CubeListBuilder.create(), PartPose.offset(2.5f, 0.75f, -3f));
        lAnt.addOrReplaceChild("antenna1Thing", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2f, 0f, -7.5f, 17f, 0f, 9f),
                PartPose.offsetAndRotation(-0.5f, 0f, 0f, 0f, 0f, -0.7854f));
        PartDefinition rAnt = head.addOrReplaceChild("rantennae", CubeListBuilder.create(), PartPose.offset(-2.5f, 0.75f, -3f));
        rAnt.addOrReplaceChild("atenna2Thing", CubeListBuilder.create().mirror()
                        .texOffs(0, 24).addBox(-15f, 0f, -7.5f, 17f, 0f, 9f),
                PartPose.offsetAndRotation(0.5f, 0f, 0f, 0f, 0f, 0.7854f));
        PartDefinition rleg = body.addOrReplaceChild("rleg", CubeListBuilder.create(), PartPose.offset(-1.5f, 2f, -5f));
        rleg.addOrReplaceChild("cube_r5", CubeListBuilder.create().mirror()
                        .texOffs(58, 12).addBox(-11.5f, -1f, 0f, 12f, 8f, 0f),
                PartPose.offsetAndRotation(0f, 0.5f, 0f, 0f, -0.7854f, 0f));
        body.addOrReplaceChild("rleg2", CubeListBuilder.create().mirror()
                        .texOffs(49, 0).addBox(-11.5f, -3.5f, 0f, 12f, 11f, 0f),
                PartPose.offset(-1.5f, 2f, -1.5f));
        body.addOrReplaceChild("rleg3", CubeListBuilder.create().mirror()
                        .texOffs(0, 57).addBox(-20.5f, -3.5f, 0f, 21f, 11f, 0f),
                PartPose.offsetAndRotation(-1.5f, 2f, 2f, 0f, 0.7854f, 0f));
        body.addOrReplaceChild("lleg", CubeListBuilder.create()
                        .texOffs(58, 12).addBox(-0.5f, -0.5f, 0f, 12f, 8f, 0f),
                PartPose.offsetAndRotation(1.5f, 2f, -5f, 0f, 0.7854f, 0f));
        body.addOrReplaceChild("lleg2", CubeListBuilder.create()
                        .texOffs(49, 0).addBox(-0.5f, -3.5f, 0f, 12f, 11f, 0f),
                PartPose.offset(1.5f, 2f, -1.5f));
        body.addOrReplaceChild("lleg3", CubeListBuilder.create()
                        .texOffs(0, 57).addBox(-0.5f, -3.5f, 0f, 21f, 11f, 0f),
                PartPose.offsetAndRotation(1.5f, 2f, 2f, 0f, -0.7854f, 0f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    // ------------------------------------------------------------------ gloomoth

    public static final class Moth {
        final ModelPart root, body, lAnt, rAnt, lWing, rWing, lWingS, rWingS, legs;

        Moth(ModelPart root) {
            this.root = root;
            ModelPart r = root.getChild("root");
            body = r.getChild("body");
            ModelPart head = body.getChild("head");
            lAnt = head.getChild("lantennae");
            rAnt = head.getChild("rantennae");
            lWing = body.getChild("lWing");
            rWing = body.getChild("rWing");
            lWingS = lWing.getChild("lWing_s");
            rWingS = rWing.getChild("rWing_s");
            legs = r.getChild("legs");
        }

        /** Always in flight: fast flutter, antennae up, legs tucked. */
        void animate(float time) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float flap = Mth.sin(time * 1.35f) * 0.95f - 0.1f;
            rWing.zRot = flap;
            lWing.zRot = -flap;
            float flap2 = Mth.sin(time * 1.35f - 0.5f) * 0.45f;
            rWingS.zRot = flap2;
            lWingS.zRot = -flap2;
            body.xRot = r(-10f);
            lAnt.xRot = r(40f) + Mth.sin(time * 0.2f) * 0.1f;
            rAnt.xRot = r(40f) + Mth.sin(time * 0.2f + 1f) * 0.1f;
            legs.y -= 1f;
            legs.xRot = r(25f);
        }
    }

    public static Moth moth() {
        if (moth == null) moth = new Moth(mothLayer().bakeRoot());
        return moth;
    }

    private static LayerDefinition mothLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition top = mesh.getRoot();
        PartDefinition root = top.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0f, 17.5f, 0f));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(31, 25).addBox(-2.5f, -2.5f, -1f, 5f, 5f, 7f)
                        .texOffs(0, 32).addBox(-3f, -4f, -6f, 6f, 7f, 5f),
                PartPose.ZERO);
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5f, -2f, -2.5f, 5f, 4f, 3f),
                PartPose.offset(0f, -1f, -5.5f));
        head.addOrReplaceChild("rantennae", CubeListBuilder.create()
                        .texOffs(22, 38).addBox(-7.5f, -7f, 0f, 8f, 7f, 0f),
                PartPose.offset(-1f, -2f, -2.5f));
        head.addOrReplaceChild("lantennae", CubeListBuilder.create().mirror()
                        .texOffs(22, 38).addBox(-0.5f, -7f, 0f, 8f, 7f, 0f),
                PartPose.offset(1f, -2f, -2.5f));
        PartDefinition lWing = body.addOrReplaceChild("lWing", CubeListBuilder.create(), PartPose.offset(2.5f, -2f, -2f));
        lWing.addOrReplaceChild("lWing_b", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5f, 0f, -12f, 13f, 0f, 16f),
                PartPose.ZERO);
        lWing.addOrReplaceChild("lWing_s", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(0f, 0f, -2f, 11f, 0f, 16f),
                PartPose.offset(0f, 0.25f, 0f));
        PartDefinition rWing = body.addOrReplaceChild("rWing", CubeListBuilder.create(), PartPose.offset(-2.5f, -2f, -2f));
        rWing.addOrReplaceChild("rWing_b", CubeListBuilder.create().mirror()
                        .texOffs(0, 0).addBox(-12.5f, 0f, -12f, 13f, 0f, 16f),
                PartPose.ZERO);
        rWing.addOrReplaceChild("rWing_s", CubeListBuilder.create().mirror()
                        .texOffs(0, 16).addBox(-11f, 0f, -2f, 11f, 0f, 16f),
                PartPose.offset(0f, 0.25f, 0f));
        PartDefinition legs = root.addOrReplaceChild("legs", CubeListBuilder.create(), PartPose.offset(0f, 2.5f, -2f));
        float[][] legPos = {{1f, -2f}, {-1f, -2f}, {1f, 0f}, {-1f, 0f}, {-1f, 2f}, {1f, 2f}};
        boolean[] mirror = {true, false, true, false, false, true};
        for (int i = 0; i < 6; i++) {
            CubeListBuilder leg = CubeListBuilder.create();
            if (mirror[i]) leg.mirror();
            legs.addOrReplaceChild("leg" + i, leg.texOffs(2, 11).addBox(-0.5f, 0f, 0f, 1f, 4f, 0f),
                    PartPose.offset(legPos[i][0], 0f, legPos[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
