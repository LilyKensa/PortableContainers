package dev.huey.portableContainers.utils;

import dev.huey.portableContainers.PortableContainers;
import org.bukkit.entity.Player;

public final class Carry {

  private Carry() {}

  public static boolean isCarrying(Player pl) {
    return PortableContainers.carryManager.isCarrying(pl);
  }

  public static void dropAll(Player pl) {
    PortableContainers.carryManager.dropAll(pl);
  }
}
