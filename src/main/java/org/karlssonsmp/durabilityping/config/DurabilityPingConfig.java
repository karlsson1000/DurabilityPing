package org.karlssonsmp.durabilityping.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class DurabilityPingConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("durability-ping");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("durability-ping.json");

    private static DurabilityPingConfig instance;

    public double threshold = 0.10; // 10% default
    public boolean enableSound = true;

    public static DurabilityPingConfig getInstance() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static DurabilityPingConfig load() {
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                DurabilityPingConfig config = GSON.fromJson(reader, DurabilityPingConfig.class);
                if (config != null) return config;
            } catch (IOException | JsonParseException e) {
                LOGGER.warn("Could not read config, using defaults", e);
                return new DurabilityPingConfig();
            }
        }

        DurabilityPingConfig config = new DurabilityPingConfig();
        config.save();
        return config;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(PATH)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }
}