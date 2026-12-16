package pl.gazikclient.render;

import com.google.gson.JsonObject;
import pl.gazikclient.CosmeticSync;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.OverlayTexture;

/**
 * Basic geometric GazikClient cosmetics. Items are intentionally simple solid-color
 * models so they do not depend on third-party textures or a remote asset host.
 */
public final class GazikCosmeticFeatureRenderer
        extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("gazikclient", "textures/cosmetics/white.png");
    private final ModelPart hat;
    private final ModelPart cape;
    private final ModelPart leftBoot;
    private final ModelPart rightBoot;
    private final ModelPart pet;
    private final ModelPart santaBrim;
    private final ModelPart santaLower;
    private final ModelPart santaUpper;
    private final ModelPart santaPom;
    private final ModelPart hatBand;

    public GazikCosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        // Classic hat is layered for a less flat silhouette.
        root.addChild("hat", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.65F, -9.0F, -4.65F, 9.3F, 2.2F, 9.3F)
                .uv(0, 12).cuboid(-3.55F, -11.2F, -3.55F, 7.1F, 2.4F, 7.1F)
                .uv(0, 24).cuboid(-2.45F, -12.7F, -2.45F, 4.9F, 1.8F, 4.9F),
                ModelTransform.NONE);
        root.addChild("cape", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-5.0F, 0.0F, 0.0F, 10.0F, 15.0F, 1.1F)
                .uv(0, 18).cuboid(-4.4F, 14.0F, -0.05F, 8.8F, 1.5F, 1.25F),
                ModelTransform.NONE);
        // Santa hat: fluffy white brim, red stepped cone and white pom-pom.
        root.addChild("santa_brim", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.85F, -9.15F, -4.85F, 9.7F, 2.0F, 9.7F),
                ModelTransform.NONE);
        root.addChild("santa_lower", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.65F, -11.3F, -3.65F, 7.3F, 2.8F, 7.3F),
                ModelTransform.NONE);
        root.addChild("santa_upper", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.35F, -13.1F, -2.35F, 4.7F, 2.5F, 4.7F)
                .uv(0, 0).cuboid(-1.25F, -14.2F, -1.25F, 2.5F, 1.7F, 2.5F),
                ModelTransform.NONE);
        root.addChild("santa_pom", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-1.5F, -15.1F, -1.5F, 3.0F, 3.0F, 3.0F),
                ModelTransform.NONE);
        root.addChild("hat_band", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.95F, -9.45F, -4.95F, 9.9F, 0.75F, 9.9F),
                ModelTransform.NONE);
        root.addChild("left_boot", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.1F, 9.0F, -2.5F, 4.2F, 3.0F, 5.0F),
                ModelTransform.NONE);
        root.addChild("right_boot", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.1F, 9.0F, -2.5F, 4.2F, 3.0F, 5.0F),
                ModelTransform.NONE);
        root.addChild("pet", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F),
                ModelTransform.NONE);
        ModelPart baked = TexturedModelData.of(data, 64, 64).createModel();
        hat = baked.getChild("hat");
        cape = baked.getChild("cape");
        leftBoot = baked.getChild("left_boot");
        rightBoot = baked.getChild("right_boot");
        pet = baked.getChild("pet");
        santaBrim = baked.getChild("santa_brim");
        santaLower = baked.getChild("santa_lower");
        santaUpper = baked.getChild("santa_upper");
        santaPom = baked.getChild("santa_pom");
        hatBand = baked.getChild("hat_band");
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state == null || state.name == null || state.name.isBlank()) return;
        JsonObject profile = CosmeticSync.get(state.name);
        if (profile == null) return;
        JsonObject equipment = profile.has("equipment") && profile.get("equipment").isJsonObject()
                ? profile.getAsJsonObject("equipment") : new JsonObject();
        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        PlayerEntityModel model = getContextModel();

        String hatId = value(equipment, "hat").toLowerCase(java.util.Locale.ROOT);
        if (!hatId.isEmpty()) {
            matrices.push();
            model.head.rotate(matrices);
            if (isSantaHat(hatId)) {
                renderPart(santaBrim, matrices, vertices, light, 0xFFF4F0E8);
                renderPart(santaLower, matrices, vertices, light, 0xFFC91F35);
                renderPart(santaUpper, matrices, vertices, light, 0xFFB8172D);
                renderPart(santaPom, matrices, vertices, light, 0xFFFFFAF0);
                renderPart(hatBand, matrices, vertices, light, 0xFFFFFFFF);
            } else {
                renderPart(hat, matrices, vertices, light, colorFor(hatId, 0xFFE04B55));
            }
            matrices.pop();
        }

        String capeId = value(equipment, "cape");
        if (!capeId.isEmpty()) {
            matrices.push();
            model.body.rotate(matrices);
            matrices.translate(0.0, 0.0, 0.18);
            renderPart(cape, matrices, vertices, light, colorFor(capeId, 0xFFE02D3F));
            matrices.pop();
        }

        String bootsId = value(equipment, "boots");
        if (!bootsId.isEmpty()) {
            matrices.push();
            model.leftLeg.rotate(matrices);
            renderPart(leftBoot, matrices, vertices, light, colorFor(bootsId, 0xFF35B6C8));
            matrices.pop();
            matrices.push();
            model.rightLeg.rotate(matrices);
            renderPart(rightBoot, matrices, vertices, light, colorFor(bootsId, 0xFF35B6C8));
            matrices.pop();
        }

        String petId = value(equipment, "pet");
        if (!petId.isEmpty()) {
            matrices.push();
            // A small floating companion follows just behind the player's left side.
            matrices.translate(-0.48, 0.15 + Math.sin(state.age * 0.12) * 0.045, 0.30);
            float scale = 0.42F;
            matrices.scale(scale, scale, scale);
            renderPart(pet, matrices, vertices, light, colorFor(petId, 0xFF65C66D));
            matrices.pop();
        }
    }

    private static void renderPart(ModelPart part, MatrixStack matrices, VertexConsumer vertices, int light, int color) {
        part.render(matrices, vertices, light, OverlayTexture.DEFAULT_UV, color);
    }

    private static boolean isSantaHat(String id) {
        return id.contains("santa") || id.contains("mikolaj") || id.contains("mikołaj")
                || id.contains("christmas") || id.contains("xmas");
    }

    private static String value(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive()
                ? object.get(key).getAsString() : "";
    }

    private static int colorFor(String id, int fallback) {
        if (id.contains("red") || id.contains("fire") || id.contains("flame")) return 0xFFE44737;
        if (id.contains("crown") || id.contains("gold")) return 0xFFFFD34E;
        if (id.contains("shadow") || id.contains("ninja")) return 0xFF4A4D62;
        if (id.contains("diamond") || id.contains("neon")) return 0xFF43D5E8;
        if (id.contains("slime")) return 0xFF67D36E;
        if (id.contains("bee")) return 0xFFFFD34E;
        if (id.contains("dragon")) return 0xFF55A66C;
        return fallback;
    }
}
