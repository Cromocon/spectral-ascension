package cromocon.spectralascension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.item.SAArmorItem;
import de.dafuqs.spectrum.items.armor.BedrockArmorItem;
import de.dafuqs.spectrum.render.RenderingContext;
import de.dafuqs.spectrum.render.armor.BedrockArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Dettagli dell'armatura indossata (approvati il 2026-12-09, misure in
 * design/texture/proposte/armor_look/approvato_t6_base/FINALI.md): il modello bedrock di Spectrum più 8 cubetti
 * (gemme dell'elmo, occhio della corazza, fibbia e gemme dei gambali, anello e punte degli stivali) e una gemma in
 * rilievo sul mantello. Vale per tutti i tier (T6-T9): la geometria è la stessa, cambia la texture (il T9 è animato e la
 * gemma del mantello ne segue i fotogrammi, perché prende la texture da getArmorTexture come l'armatura).
 */
@EventBusSubscriber(modid = SpectralAscension.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SAArmorDetails {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(SpectralAscension.id("armor_detail"), "main");

    /** Gemma del mantello: stesso pivot del mantello di Spectrum (BedrockArmorCapeModel), texture 128×128. */
    private static final ModelPart CAPE_GEM = capeGem();
    private static final Tuple<Float, Float> DEFAULT_CAPE_ROTATION = new Tuple<>(0F, 0F);

    private SAArmorDetails() {
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, SAArmorDetails::createLayer);
    }

    /** Il mesh di Spectrum (BedrockArmorModel.getMeshDefinition, lo stesso di BEDROCK_LAYER) più i nostri cubi. */
    private static LayerDefinition createLayer() {
        MeshDefinition mesh = BedrockArmorModel.getMeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition rightLeg = root.getChild("right_leg");
        PartDefinition leftLeg = root.getChild("left_leg");
        // Gamba e stivale destri rifatti con inflate 0,1 e 0,2 (Spectrum: 0,149 e 0,249) contro lo sfarfallio con
        // la gamba e lo stivale sinistri (0,15 e 0,25). Stessi cubi e UV di Spectrum 1.13.
        PartDefinition rightLegArmor = rightLeg.addOrReplaceChild("right_leg_armor", CubeListBuilder.create().texOffs(59, 28)
                .addBox(-2.5F, -0.15F, -2.5F, 5, 10, 5, new CubeDeformation(0.1F)), PartPose.ZERO);
        PartDefinition rightBoot = rightLeg.addOrReplaceChild("right_boot", CubeListBuilder.create().texOffs(0, 61)
                .addBox(-2.5F, 9.15F, -2.5F, 5, 3, 5, new CubeDeformation(0.2F)), PartPose.ZERO);
        // Ogni cubo è figlio della parte del suo slot, così si vede solo col pezzo giusto: testa (HEAD), corpo
        // (CHEST), *_leg_armor (LEGS), *_boot (FEET). Box relativi al pivot della parte (gambe: ±1,9, 12, 0).
        detail(root.getChild("head"), "sa_helmet_gems", 32, 76, 1, -7.5F, -5.95F, 3, 3, 1);
        PartDefinition body = root.getChild("body");
        detail(body, "sa_eye_frame", 32, 94, -3, 0.05F, -3.95F, 6, 4, 1);
        // Piano di profondità 0 rientrato nella cornice, con la SOLA faccia davanti (NORTH): con le due facce sullo stesso
        // punto lottano (z-fighting) e da accovacciati la faccia dietro, che campiona i pixel specchiati u 53-56, ogni tanto vince.
        body.addOrReplaceChild("sa_eye_pupil", CubeListBuilder.create().texOffs(49, 95)
                .addBox(-2, 2, -3.5F, 4, 1, 0, java.util.EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        detail(rightLegArmor, "sa_buckle", 52, 76, -3.55F, 2, -1, 1, 3, 2);
        detail(leftLeg.getChild("left_leg_armor"), "sa_waist_gems", 60, 76, -2, 0, -3.4F, 3, 2, 1);
        PartDefinition leftBoot = leftLeg.getChild("left_boot");
        detail(leftBoot, "sa_boot_ring", 32, 84, -3, 8.5F, -3, 6, 2, 6);
        detail(rightBoot, "sa_boot_tip", 58, 84, -3, 11.3F, -3.25F, 2, 1, 2);
        detail(leftBoot, "sa_boot_tip", 68, 84, 1, 11.35F, -3.25F, 2, 1, 2);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void detail(PartDefinition parent, String name, int u, int v, float x, float y, float z, float w, float h, float d) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d), PartPose.ZERO);
    }

    private static ModelPart capeGem() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cape", CubeListBuilder.create().texOffs(60, 94)
                .addBox(-3.5F, 2.0F, -1.0F, 3, 3, 1), PartPose.offset(0, 0.5F, 2.9F));
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    /** Il nostro strato con la gemma del mantello, sugli stessi renderer dove Spectrum mette il suo (BedrockCapeRenderer). */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) addCapeGemLayer(event.getSkin(skin));
        for (EntityType<?> type : event.getEntityTypes()) addCapeGemLayer(event.getRenderer(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addCapeGemLayer(EntityRenderer<?> renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
            living.addLayer(new CapeGemLayer(living));
        }
    }

    /**
     * Disegna solo la gemma, con la stessa posa che BedrockCapeRenderer.BedrockCapeLayer (Spectrum 1.13) dà al
     * mantello: niente mixin né accesso alle classi del mantello. Se Spectrum cambia la posa, la gemma va riallineata.
     */
    private static final class CapeGemLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
        CapeGemLayer(RenderLayerParent<T, M> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            // Col volo dell'elitra Spectrum non disegna il mantello: niente gemma.
            if (!(chest.getItem() instanceof SAArmorItem armor) || RenderingContext.isElytraRendered) return;
            Tuple<Float, Float> rotation = entity instanceof Player player
                    ? BedrockArmorModel.computeFrontClothRotation(player, partialTick) : DEFAULT_CAPE_ROTATION;
            float side = rotation.getB();
            ResourceLocation texture = armor.getArmorTexture(chest, entity, EquipmentSlot.CHEST, BedrockArmorItem.ARMOR_MATERIAL_LAYER, true);
            pose.pushPose();
            pose.translate(0, -0.05, 0);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.clamp(-rotation.getA(), -30F, 45F)));
            pose.mulPose(Axis.ZP.rotationDegrees(side / 2F));
            pose.mulPose(Axis.YP.rotationDegrees(180F - side / 3.5F));
            pose.translate(0, 0.05, -0.325);
            if (entity.isCrouching()) pose.translate(0, 0.15, 0.125);
            CAPE_GEM.render(pose, buffers.getBuffer(RenderType.entitySolid(texture)), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
