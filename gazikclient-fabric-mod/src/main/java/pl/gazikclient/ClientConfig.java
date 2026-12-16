package pl.gazikclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("gazikclient.json");

    public boolean lowFire = true;
    public boolean lowShield = true;
    public boolean showFps = false;
    public boolean showCoords = false;
    public boolean showKeystrokes = false;
    public boolean showPing = false;
    public boolean showArmorStatus = false;
    public int fpsX=8, fpsY=8, coordsX=8, coordsY=24, keysX=8, keysY=48, pingX=8, pingY=122, armorX=8, armorY=144;
    public boolean toggleSprint = false;
    public boolean showCps = false;
    public boolean showEffects = false;
    public boolean showItemCooldown = false;
    public int cpsX = 8, cpsY = 166, effectsX = 8, effectsY = 190, cooldownX = 8, cooldownY = 214;
    public boolean showWaypoints = true;
    public boolean zoomEnabled = false;
    public boolean gammaBoost = false;
    public boolean showCrosshair = false;
    public boolean showBiome = false;
    public boolean showDirection = false;
    public boolean showWorldTime = false;
    public boolean showHeldDurability = false;
    public boolean showSpeed = false;
    public boolean showDimension = false;
    public boolean showTntCountdown = false;
    public List<Waypoint> waypoints = new ArrayList<>();
    public static final class Waypoint {
        public String name;
        public String dimension;
        public int x, y, z;
        public Waypoint() {}
        public Waypoint(String name, String dimension, int x, int y, int z) {
            this.name=name; this.dimension=dimension; this.x=x; this.y=y; this.z=z;
        }
    }

    private static ClientConfig INSTANCE = new ClientConfig();

    public static ClientConfig get() { return INSTANCE; }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ClientConfig loaded = GSON.fromJson(Files.readString(FILE), ClientConfig.class);
                if (loaded != null) INSTANCE = loaded;
            }
        } catch (Exception e) {
            System.err.println("[GazikClient] Nie udało się wczytać configu: " + e.getMessage());
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[GazikClient] Nie udało się zapisać configu: " + e.getMessage());
        }
    }
}
