package dev.huey.portableContainers.managers;

import dev.huey.portableContainers.PortableContainers;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;

public class TranslationsManager {

  public final MiniMessage miniMessage = MiniMessage.miniMessage();

  public YamlConfiguration translations = new YamlConfiguration();

  public TranslationsManager() {
    reload();
  }

  public void reload() {
    saveBundled(ConfigManager.defaultLocale);

    String locale = PortableContainers.configManager.getLocale();
    if (!isUsable(locale)) {
      PortableContainers.inst.getLogger().warning(
        "Language file lang/" + locale + ".yml not found, falling back to " + ConfigManager.defaultLocale
      );
      locale = ConfigManager.defaultLocale;
    }

    translations = YamlConfiguration.loadConfiguration(file(locale));
    // Keys missing from a user-edited file fall back to the bundled defaults.
    YamlConfiguration bundled = loadBundled(ConfigManager.defaultLocale);
    if (bundled != null) translations.setDefaults(bundled);
  }

  public String getRaw(String key) {
    return translations.getString(key);
  }

  public Component get(String key, TagResolver... resolvers) {
    String raw = getRaw(key);
    if (raw == null) return Component.text(key);
    return miniMessage.deserialize(raw, resolvers);
  }

  public File file(String locale) {
    return new File(PortableContainers.inst.getDataFolder(), path(locale));
  }

  public String path(String locale) {
    return "lang/" + locale + ".yml";
  }

  // The locale becomes part of a file path, so reject anything that could escape the lang folder.
  public boolean isUsable(String locale) {
    if (!locale.matches("[A-Za-z0-9_-]+")) return false;
    saveBundled(locale);
    return file(locale).isFile();
  }

  public void saveBundled(String locale) {
    if (file(locale).exists()) return;
    if (PortableContainers.inst.getResource(path(locale)) == null) return;
    PortableContainers.inst.saveResource(path(locale), false);
  }

  public YamlConfiguration loadBundled(String locale) {
    InputStream stream = PortableContainers.inst.getResource(path(locale));
    if (stream == null) return null;
    return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
  }
}
