package dev.huey.portableContainers.managers;

import dev.huey.portableContainers.PortableContainers;
import dev.huey.portableContainers.utils.Carry;
import dev.huey.portableContainers.utils.Trans;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class EventsManager implements Listener {

  public EventsManager() {
    PortableContainers.inst.getServer().getPluginManager().registerEvents(this, PortableContainers.inst);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onInteract(PlayerInteractEvent ev) {
    if (ev.getAction() != Action.RIGHT_CLICK_BLOCK || ev.getHand() != EquipmentSlot.HAND) return;

    Player pl = ev.getPlayer();
    if (!pl.getInventory().getItemInMainHand().isEmpty() || !pl.getInventory().getItemInOffHand().isEmpty()) return;

    Block block = ev.getClickedBlock();
    CarryManager carry = PortableContainers.carryManager;

    if (pl.isSneaking() && carry.isContainer(block.getType())) {
      ev.setCancelled(true);
      if (!carry.canPickUp(pl)) {
        pl.sendActionBar(Trans.$("container.limit-reached"));
        return;
      }
      Component name = Component.translatable(block.getType().translationKey());
      carry.pickUp(pl, block);
      pl.sendActionBar(Trans.$("container.picked-up", Placeholder.component("container", name)));
    } else if (Carry.isCarrying(pl)) {
      ev.setCancelled(true);
      Component name = Component.translatable(carry.peek(pl).getType().translationKey());
      if (carry.putDown(pl, block, ev.getBlockFace())) {
        pl.sendActionBar(Trans.$("container.put-down", Placeholder.component("container", name)));
      }
    }
  }

  @EventHandler(ignoreCancelled = true)
  public void onPickupItem(EntityPickupItemEvent ev) {
    CarryManager carry = PortableContainers.carryManager;
    ItemStack stack = ev.getItem().getItemStack();
    if (!carry.isDropped(stack)) return;

    ev.setCancelled(true);
    if (!(ev.getEntity() instanceof Player pl) || !carry.canPickUp(pl)) return;
    ev.getItem().remove();
    carry.carryDropped(pl, stack);
    Component name = Component.translatable(stack.getType().translationKey());
    pl.sendActionBar(Trans.$("container.picked-up", Placeholder.component("container", name)));
  }

  @EventHandler(ignoreCancelled = true)
  public void onHopperPickup(InventoryPickupItemEvent ev) {
    if (PortableContainers.carryManager.isDropped(ev.getItem().getItemStack())) ev.setCancelled(true);
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent ev) {
    PortableContainers.carryManager.detach(ev.getPlayer());
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent ev) {
    Player pl = ev.getPlayer();
    // Passengers can't be attached before the player has finished joining.
    PortableContainers.inst.getServer().getScheduler().runTask(PortableContainers.inst, () -> {
      if (pl.isOnline()) PortableContainers.carryManager.restore(pl);
    });
  }

  @EventHandler
  public void onDeath(PlayerDeathEvent ev) {
    Carry.dropAll(ev.getPlayer());
  }

  // Teleporting detaches passengers, so the stack is rebuilt once the player has arrived.
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onTeleport(PlayerTeleportEvent ev) {
    Player pl = ev.getPlayer();
    if (!Carry.isCarrying(pl)) return;
    PortableContainers.inst.getServer().getScheduler().runTask(PortableContainers.inst, () -> {
      if (pl.isOnline()) PortableContainers.carryManager.refresh(pl);
    });
  }
}
