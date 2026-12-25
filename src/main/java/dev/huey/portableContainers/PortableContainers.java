package dev.huey.portableContainers;

import dev.huey.portableContainers.managers.CarryManager;
import dev.huey.portableContainers.managers.ConfigManager;
import dev.huey.portableContainers.managers.EventsManager;
import dev.huey.portableContainers.managers.TranslationsManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class PortableContainers extends JavaPlugin {

  public static PortableContainers inst;
  public static ConfigManager configManager;
  public static TranslationsManager translationsManager;
  public static CarryManager carryManager;
  public static EventsManager eventsManager;

  @Override
  public void onEnable() {
    inst = this;
    configManager = new ConfigManager();
    translationsManager = new TranslationsManager();
    carryManager = new CarryManager();
    eventsManager = new EventsManager();
    carryManager.restoreEveryone();
  }

  @Override
  public void onDisable() {
    carryManager.detachEveryone();
    eventsManager = null;
    carryManager = null;
    translationsManager = null;
    configManager = null;
    inst = null;
  }
}
