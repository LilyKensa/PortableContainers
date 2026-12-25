package dev.huey.portableContainers.utils;

import dev.huey.portableContainers.PortableContainers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public final class Trans {

  private Trans() {}

  public static Component $(String key, TagResolver... resolvers) {
    return PortableContainers.translationsManager.get(key, resolvers);
  }
}
