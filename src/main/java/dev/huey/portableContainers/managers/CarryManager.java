package dev.huey.portableContainers.managers;

import dev.huey.portableContainers.PortableContainers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class CarryManager {

  public final NamespacedKey slownessKey = new NamespacedKey(PortableContainers.inst, "carry-slowness");

  public final NamespacedKey carriedKey = new NamespacedKey(PortableContainers.inst, "carried-containers");

  public final NamespacedKey droppedKey = new NamespacedKey(PortableContainers.inst, "dropped-container");

  // Each carried container is a full item (BlockStateMeta) so contents and name survive the trip.
  public final Map<UUID, List<Carried>> carried = new HashMap<>();
  public final Map<UUID, List<ItemDisplay>> displays = new HashMap<>();

  // yaw is random per container, so a stack looks hand-piled yet stays stable across refreshes.
  public record Carried(ItemStack item, float yaw) {}

  // Two pixels of air so the bottom container does not clip into the head.
  public final float headClearance = 2 / 16f;

  // The barrel model renders one pixel higher than its centre implies.
  public float modelOffset(Material type) {
    return type == Material.BARREL ? -1 / 16f : 0f;
  }

  // Chest models are 14/16 of a block tall; barrels are full blocks.
  public float modelHeight(Material type) {
    return type == Material.BARREL ? 1f : 0.875f;
  }

  public boolean isContainer(Material type) {
    return type == Material.CHEST || type == Material.BARREL || Tag.COPPER_CHESTS.isTagged(type);
  }

  public int count(Player pl) {
    return carried.getOrDefault(pl.getUniqueId(), List.of()).size();
  }

  public boolean isCarrying(Player pl) {
    return count(pl) > 0;
  }

  public boolean canPickUp(Player pl) {
    return count(pl) < PortableContainers.configManager.getMaxContainers();
  }

  public void pickUp(Player pl, Block block) {
    ItemStack item = new ItemStack(block.getType());
    BlockState state = block.getState();
    item.editMeta(BlockStateMeta.class, meta -> meta.setBlockState(state));

    // Emptied first, otherwise removing the block would drop the contents on the ground.
    if (state instanceof Chest chest) chest.getBlockInventory().clear();
    else if (state instanceof Container container) container.getInventory().clear();
    block.setType(Material.AIR);

    carried.computeIfAbsent(pl.getUniqueId(), id -> new ArrayList<>()).add(new Carried(item, ThreadLocalRandom.current().nextFloat() * 360));
    refresh(pl);
  }

  // Returns false when the spot is taken or the player is standing in it.
  public boolean putDown(Player pl, Block clicked, BlockFace face) {
    List<Carried> stack = carried.get(pl.getUniqueId());
    if (stack == null || stack.isEmpty()) return false;

    Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
    if (!target.isReplaceable()) return false;
    if (BoundingBox.of(target).overlaps(pl.getBoundingBox())) return false;

    ItemStack item = stack.getLast().item();
    BlockData data = item.getType().createBlockData();
    if (data instanceof Directional directional) directional.setFacing(pl.getFacing().getOppositeFace());
    if (data instanceof Waterlogged waterlogged) waterlogged.setWaterlogged(target.getType() == Material.WATER);
    if (data instanceof org.bukkit.block.data.type.Chest chestData && !pl.isSneaking()) connectChest(chestData, target);
    // Physics lets the neighbouring half update its own type to complete the double chest.
    target.setBlockData(data, true);

    if (item.getItemMeta() instanceof BlockStateMeta meta
      && meta.getBlockState() instanceof Container saved
      && target.getState() instanceof Container placed) {
      placed.getSnapshotInventory().setContents(saved.getSnapshotInventory().getContents());
      placed.customName(saved.customName());
      placed.update();
    }

    stack.removeLast();
    refresh(pl);
    return true;
  }

  public ItemStack peek(Player pl) {
    List<Carried> stack = carried.get(pl.getUniqueId());
    return stack == null || stack.isEmpty() ? null : stack.getLast().item();
  }

  // Mirrors vanilla: a single chest with the same facing on the clockwise side makes this LEFT, counterclockwise RIGHT.
  public void connectChest(org.bukkit.block.data.type.Chest data, Block target) {
    BlockFace[] ring = { BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST };
    int facing = List.of(ring).indexOf(data.getFacing());
    if (facing < 0) return;
    if (isSinglePartner(data, target.getRelative(ring[(facing + 1) % 4]))) {
      data.setType(org.bukkit.block.data.type.Chest.Type.LEFT);
    } else if (isSinglePartner(data, target.getRelative(ring[(facing + 3) % 4]))) {
      data.setType(org.bukkit.block.data.type.Chest.Type.RIGHT);
    }
  }

  public boolean isSinglePartner(org.bukkit.block.data.type.Chest data, Block neighbor) {
    return neighbor.getBlockData() instanceof org.bukkit.block.data.type.Chest other
      && other.getMaterial() == data.getMaterial()
      && other.getFacing() == data.getFacing()
      && other.getType() == org.bukkit.block.data.type.Chest.Type.SINGLE;
  }

  // Only on death. The drops are marked so that whoever walks over them carries them again instead of pocketing them.
  public void dropAll(Player pl) {
    List<Carried> stack = carried.get(pl.getUniqueId());
    detach(pl);
    pl.getPersistentDataContainer().remove(carriedKey);
    if (stack == null) return;
    for (Carried entry : stack) {
      ItemStack marked = entry.item().clone();
      marked.editMeta(meta -> meta.getPersistentDataContainer().set(droppedKey, PersistentDataType.BYTE, (byte) 1));
      pl.getWorld().dropItemNaturally(pl.getLocation(), marked, drop -> {
        drop.setUnlimitedLifetime(true);
        drop.setInvulnerable(true);
      });
    }
  }

  public boolean isDropped(ItemStack item) {
    return item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(droppedKey);
  }

  // Puts a dropped container straight onto the player's head.
  public void carryDropped(Player pl, ItemStack dropped) {
    ItemStack item = dropped.clone();
    item.editMeta(meta -> meta.getPersistentDataContainer().remove(droppedKey));
    carried.computeIfAbsent(pl.getUniqueId(), id -> new ArrayList<>())
      .add(new Carried(item, ThreadLocalRandom.current().nextFloat() * 360));
    refresh(pl);
  }

  // Quit / plugin disable: the containers vanish from the world but stay saved on the player (see persist).
  public void detach(Player pl) {
    carried.remove(pl.getUniqueId());
    clearDisplays(pl);
    applySlowness(pl, 0);
  }

  public void detachEveryone() {
    for (Player pl : PortableContainers.inst.getServer().getOnlinePlayers()) detach(pl);
  }

  // Written on every change, so a crash loses nothing either.
  public void persist(Player pl) {
    List<Carried> stack = carried.getOrDefault(pl.getUniqueId(), List.of());
    if (stack.isEmpty()) {
      pl.getPersistentDataContainer().remove(carriedKey);
      return;
    }
    byte[] bytes = ItemStack.serializeItemsAsBytes(stack.stream().map(Carried::item).toList());
    pl.getPersistentDataContainer().set(carriedKey, PersistentDataType.BYTE_ARRAY, bytes);
  }

  public void restore(Player pl) {
    byte[] bytes = pl.getPersistentDataContainer().get(carriedKey, PersistentDataType.BYTE_ARRAY);
    if (bytes == null) {
      applySlowness(pl, 0); // clears a modifier left behind by a crash
      return;
    }
    List<Carried> stack = new ArrayList<>();
    for (ItemStack item : ItemStack.deserializeItemsFromBytes(bytes)) {
      stack.add(new Carried(item, ThreadLocalRandom.current().nextFloat() * 360));
    }
    carried.put(pl.getUniqueId(), stack);
    refresh(pl);
  }

  public void restoreEveryone() {
    for (Player pl : PortableContainers.inst.getServer().getOnlinePlayers()) restore(pl);
  }

  // Rebuilds the head stack and slowness from the carried list; also repairs displays lost to teleports.
  public void refresh(Player pl) {
    clearDisplays(pl);
    List<Carried> stack = carried.getOrDefault(pl.getUniqueId(), List.of());
    List<ItemDisplay> spawned = new ArrayList<>();

    // The display model is centred on its origin, so a model of height h starts h/2 below it.
    float base = headClearance;
    for (Carried entry : stack) {
      float modelHeight = modelHeight(entry.item().getType());
      float height = base + modelHeight / 2 + modelOffset(entry.item().getType());
      base += modelHeight;
      ItemStack item = entry.item();
      // Display rotation tilts its translation, so it must not inherit the player's yaw/pitch.
      Location origin = pl.getLocation();
      origin.setYaw(0);
      origin.setPitch(0);
      ItemDisplay display = pl.getWorld().spawn(origin, ItemDisplay.class, entity -> {
        entity.setItemStack(new ItemStack(item.getType()));
        entity.setPersistent(false);
        entity.setTransformation(new Transformation(
          new Vector3f(0, height, 0), new AxisAngle4f((float) Math.toRadians(entry.yaw()), 0, 1, 0),
          new Vector3f(1), new AxisAngle4f()
        ));
      });
      pl.addPassenger(display);
      spawned.add(display);
    }

    if (spawned.isEmpty()) displays.remove(pl.getUniqueId());
    else displays.put(pl.getUniqueId(), spawned);
    applySlowness(pl, stack.size());
    persist(pl);
  }

  public void clearDisplays(Player pl) {
    List<ItemDisplay> old = displays.remove(pl.getUniqueId());
    if (old != null) old.forEach(ItemDisplay::remove);
  }

  public void applySlowness(Player pl, int count) {
    AttributeInstance speed = pl.getAttribute(Attribute.MOVEMENT_SPEED);
    if (speed == null) return;
    speed.removeModifier(slownessKey);
    if (count == 0) return;
    double slowness = Math.min(0.9, count * PortableContainers.configManager.getSlownessPerContainer());
    speed.addModifier(new AttributeModifier(slownessKey, -slowness, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
  }
}
