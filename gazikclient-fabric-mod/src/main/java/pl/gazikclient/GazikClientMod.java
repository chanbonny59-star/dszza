package pl.gazikclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import pl.gazikclient.render.GazikCosmeticFeatureRenderer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.Deque;

public class GazikClientMod implements ClientModInitializer {
    public static KeyBinding MENU_KEY;
    public static KeyBinding ZOOM_KEY;
    private static double savedGamma = -1;
    private static int savedFov = -1;
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown = false, wasRightDown = false;
    private static double lastSpeedX, lastSpeedZ;
    private static int speedSampleTicks = 0;
    private static double blocksPerSecond = 0.0;

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        MENU_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.gazikclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.MISC_CATEGORY));
        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.gazikclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyBinding.MISC_CATEGORY));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer) {
                @SuppressWarnings("unchecked")
                FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> playerContext =
                    (FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) entityRenderer;
                helper.register(new GazikCosmeticFeatureRenderer(playerContext));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CosmeticSync.tick(client);
            if (client.getWindow() != null) {
                boolean leftDown = org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
                boolean rightDown = org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
                long now = System.currentTimeMillis();
                if (leftDown && !wasLeftDown) LEFT_CLICKS.addLast(now);
                if (rightDown && !wasRightDown) RIGHT_CLICKS.addLast(now);
                wasLeftDown = leftDown; wasRightDown = rightDown;
                while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000) LEFT_CLICKS.removeFirst();
                while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000) RIGHT_CLICKS.removeFirst();
            }
            boolean openMenu = false;
            while (MENU_KEY.wasPressed()) openMenu = !openMenu;

            // RIGHT SHIFT opens the unified GazikClient menu.
            // All client options are available from this one dashboard.
            if (openMenu) {
                if (client.currentScreen instanceof GazikHudEditorScreen) client.setScreen(null);
                else client.setScreen(new GazikHudEditorScreen());
            }
            ClientConfig cfg = ClientConfig.get();
            if (client.player != null && client.world != null) {
                if (speedSampleTicks == 0) {
                    lastSpeedX = client.player.getX();
                    lastSpeedZ = client.player.getZ();
                }
                speedSampleTicks++;
                if (speedSampleTicks >= 20) {
                    double dx = client.player.getX() - lastSpeedX;
                    double dz = client.player.getZ() - lastSpeedZ;
                    blocksPerSecond = Math.sqrt(dx * dx + dz * dz);
                    lastSpeedX = client.player.getX();
                    lastSpeedZ = client.player.getZ();
                    speedSampleTicks = 0;
                }
                if (cfg.gammaBoost) {
                    if (savedGamma < 0) savedGamma = client.options.getGamma().getValue();
                    client.options.getGamma().setValue(16.0);
                } else if (savedGamma >= 0) {
                    client.options.getGamma().setValue(savedGamma);
                    savedGamma = -1;
                }
                if (cfg.zoomEnabled && ZOOM_KEY.isPressed()) {
                    if (savedFov < 0) savedFov = client.options.getFov().getValue();
                    client.options.getFov().setValue(30);
                } else if (savedFov >= 0) {
                    client.options.getFov().setValue(savedFov);
                    savedFov = -1;
                }
            }
            if (cfg.toggleSprint && client.player != null && client.options.forwardKey.isPressed()
                    && !client.options.sneakKey.isPressed()) client.player.setSprinting(true);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;
            ClientConfig cfg = ClientConfig.get();
            if (cfg.showFps) panel(context, client, "FPS: " + client.getCurrentFps(), cfg.fpsX, cfg.fpsY);
            if (cfg.showCoords) { var p = client.player.getBlockPos(); panel(context, client, "X " + p.getX() + "   Y " + p.getY() + "   Z " + p.getZ(), cfg.coordsX, cfg.coordsY); }
            if (cfg.showPing) { String ping="Ping: --"; try { var e=client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()); if(e!=null) ping="Ping: "+e.getLatency()+" ms"; } catch(Exception ignored){} panel(context,client,ping,cfg.pingX,cfg.pingY); }
            if (cfg.showArmorStatus) { int y=cfg.armorY; for (var item: client.player.getArmorItems()) if(!item.isEmpty()) { panel(context,client,item.getName().getString()+": "+(item.getMaxDamage()-item.getDamage()),cfg.armorX,y); y+=14; } }
            if (cfg.showKeystrokes) { int x=cfg.keysX,y=cfg.keysY; drawKey(context,client,"W",client.options.forwardKey,x+22,y); drawKey(context,client,"A",client.options.leftKey,x,y+21); drawKey(context,client,"S",client.options.backKey,x+22,y+21); drawKey(context,client,"D",client.options.rightKey,x+44,y+21); drawKey(context,client,"JUMP",client.options.jumpKey,x+5,y+42); }
            if (cfg.showCps) panel(context, client, "LMB " + LEFT_CLICKS.size() + "  |  RMB " + RIGHT_CLICKS.size(), cfg.cpsX, cfg.cpsY);
            if (cfg.showItemCooldown) {
                int cooldown = Math.round(client.player.getAttackCooldownProgress(0.0f) * 100.0f);
                panel(context, client, "Attack cooldown: " + cooldown + "%", cfg.cooldownX, cfg.cooldownY);
            }
            if (cfg.showEffects) {
                int ey = cfg.effectsY;
                for (var effect : client.player.getStatusEffects()) {
                    String name = effect.getEffectType().value().getName().getString();
                    int seconds = Math.max(0, effect.getDuration() / 20);
                    panel(context, client, name + " " + seconds + "s", cfg.effectsX, ey);
                    ey += 16;
                }
            }
            if (cfg.showWaypoints && client.world != null) {
                int wy = 8;
                String dimension = client.world.getRegistryKey().getValue().toString();
                for (ClientConfig.Waypoint wp : cfg.waypoints) {
                    if (wp.dimension != null && !wp.dimension.equals(dimension)) continue;
                    double dx=wp.x-client.player.getX(), dy=wp.y-client.player.getY(), dz=wp.z-client.player.getZ();
                    int distance=(int)Math.sqrt(dx*dx+dy*dy+dz*dz);
                    panel(context, client, wp.name + " ["+wp.x+" "+wp.y+" "+wp.z+"] "+distance+"m", 8, wy);
                    wy += 16;
                }
            }
            if (cfg.showCrosshair) {
                int cx=client.getWindow().getScaledWidth()/2, cy=client.getWindow().getScaledHeight()/2;
                context.fill(cx-7,cy,cx+8,cy+1,0xFFFF8A00);
                context.fill(cx,cy-7,cx+1,cy+8,0xFFFF8A00);
            }
            if (cfg.showBiome && client.world != null) {
                String biome = client.world.getBiome(client.player.getBlockPos()).getKey()
                    .map(key -> key.getValue().toString()).orElse("unknown");
                panel(context, client, "Biome: " + biome, 8, 236);
            }
            if (cfg.showDirection) {
                panel(context, client, "Kierunek: " + client.player.getHorizontalFacing().asString().toUpperCase(), 8, 252);
            }
            if (cfg.showWorldTime && client.world != null) {
                long ticks = Math.floorMod(client.world.getTimeOfDay() + 6000L, 24000L);
                int hour = (int)(ticks / 1000L);
                int minute = (int)((ticks % 1000L) * 60L / 1000L);
                panel(context, client, String.format(java.util.Locale.ROOT, "Czas: %02d:%02d", hour, minute), 8, 268);
            }
            if (cfg.showHeldDurability) {
                var stack = client.player.getMainHandStack();
                if (!stack.isEmpty() && stack.isDamageable()) {
                    panel(context, client, "Trwałość: " + (stack.getMaxDamage()-stack.getDamage()) + "/" + stack.getMaxDamage(), 8, 284);
                }
            }
            if (cfg.showSpeed) {
                panel(context, client, String.format(java.util.Locale.ROOT, "Prędkość: %.2f bl/s", blocksPerSecond), 8, 300);
            }
            if (cfg.showDimension && client.world != null) {
                panel(context, client, "Wymiar: " + client.world.getRegistryKey().getValue().toString(), 8, 316);
            }
        });
    }

    private static void panel(net.minecraft.client.gui.DrawContext ctx, MinecraftClient client, String value, int x, int y) {
        int w=client.textRenderer.getWidth(value)+10; ctx.fill(x,y,x+w,y+15,0xCC101014); ctx.drawBorder(x,y,w,15,0xFFE6EAF2); ctx.drawTextWithShadow(client.textRenderer,value,x+5,y+4,0xFFFFFFFF);
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext ctx, MinecraftClient client,
                                String label, KeyBinding key, int x, int y) {
        int color = key.isPressed() ? 0xAAE52E48 : 0xAA111116;
        ctx.fill(x, y, x + (label.equals("JUMP") ? 56 : 20), y + 18, color);
        ctx.drawCenteredTextWithShadow(client.textRenderer, label,
            x + (label.equals("JUMP") ? 28 : 10), y + 5, 0xFFFFFF);
    }
}
