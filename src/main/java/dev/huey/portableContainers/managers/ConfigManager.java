package dev.huey.portableContainers.managers;

import dev.huey.portableContainers.PortableContainers;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

  public static final String defaultLocale = "en-us";

  public FileConfiguration config;

  public ConfigManager() {
    PortableContainers.inst.saveDefaultConfig();
    reload();
  }

  public void reload() {
    PortableContainers.inst.reloadConfig();
    config = PortableContainers.inst.getConfig();
  }

  public String getLocale() {
    return config.getString("locale", defaultLocale);
  }

  public int getMaxContainers() {
    return config.getInt("max-containers", 5);
  }

  // Fraction of walking speed lost per carried container.
  public double getSlownessPerContainer() {
    return config.getDouble("slowness-per-container", 0.1);
  }
}
