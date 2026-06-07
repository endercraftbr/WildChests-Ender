package com.bgsoftware.wildchests.listeners;

import com.bgsoftware.wildchests.WildChestsPlugin;
import com.bgsoftware.wildchests.api.objects.chests.Chest;
import com.bgsoftware.wildchests.api.objects.data.ChestData;
import com.bgsoftware.wildchests.key.Key;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ItemSpawnListener implements Listener {

    private final WildChestsPlugin plugin;
    
    // Cache para controlar spam de mensagens
    // Estrutura: ChestLocation -> (PlayerUUID -> (MaterialType -> LastNotificationTime))
    private final Map<String, Map<UUID, Map<Material, Long>>> notificationCache = new ConcurrentHashMap<>();

    public ItemSpawnListener(WildChestsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        Item item = event.getEntity();
        Location location = item.getLocation();
        ItemStack itemStack = item.getItemStack();

        // Verifica se há baús próximos com suction
        List<Chest> nearbyChests = plugin.getChestsManager().getNearbyChests(location);
        
        if (nearbyChests.isEmpty()) {
            return;
        }

        // Tenta adicionar o item ao primeiro baú disponível
        for (Chest chest : nearbyChests) {
            ChestData chestData = chest.getData();
            
            // Verifica se instant-collection está ativado
            if (!chestData.isInstantCollection()) {
                continue;
            }
            
            // Valida se o item pode ser coletado por este baú
            if (!canSuctionItem(item, itemStack, chestData)) {
                continue;
            }

            // Tenta adicionar o item ao baú
            Map<Integer, ItemStack> leftOvers = chest.addItems(itemStack);

            if (leftOvers.isEmpty()) {
                // Item foi completamente adicionado - cancela o spawn
                event.setCancelled(true);
                
                // Efeito visual no local do baú
                spawnSuctionParticles(chest.getLocation());
                
                // Enviar notificação para jogadores próximos
                notifyNearbyPlayers(chest, itemStack, location);
                return;
            } else if (leftOvers.size() == 1) {
                // Apenas parte do item foi adicionada
                ItemStack remaining = leftOvers.values().iterator().next();
                
                if (remaining.getAmount() < itemStack.getAmount()) {
                    // Atualiza o item que vai spawnar com a quantidade restante
                    item.setItemStack(remaining);
                    spawnSuctionParticles(chest.getLocation());
                    
                    // Notifica sobre coleta parcial
                    notifyNearbyPlayers(chest, itemStack, location);
                    return;
                }
            }
        }
    }

    private boolean canSuctionItem(Item item, ItemStack itemStack, ChestData chestData) {
        // Verifica pickup delay
        if (item.getPickupDelay() >= plugin.getSettings().maximumPickupDelay) {
            return false;
        }

        // Verifica whitelist/blacklist
        Key itemKey = Key.of(itemStack);
        
        if (!chestData.getWhitelisted().isEmpty() && !chestData.getWhitelisted().contains(itemKey)) {
            return false;
        }

        return !chestData.getBlacklisted().contains(itemKey);
    }

    private void spawnSuctionParticles(Location location) {
        if (location.getWorld() != null) {
            location.getWorld().spawnParticle(
                org.bukkit.Particle.CLOUD,
                location.getX() + 0.5,
                location.getY() + 0.5,
                location.getZ() + 0.5,
                3, 0.2, 0.2, 0.2, 0.01
            );
        }
    }

    private void notifyNearbyPlayers(Chest chest, ItemStack itemStack, Location itemLocation) {
        // Verifica se notificações estão ativadas
        if (!plugin.getSettings().suctionNotificationsEnabled) {
            return;
        }

        Location chestLocation = chest.getLocation();
        if (chestLocation.getWorld() == null) {
            return;
        }

        String chestKey = locationToKey(chestLocation);
        Material material = itemStack.getType();
        long currentTime = System.currentTimeMillis();
        int notificationRadius = plugin.getSettings().suctionNotificationRadius;
        long duplicateDelay = plugin.getSettings().suctionNotificationDuplicateDelay;

        // Buscar jogadores próximos
        for (Player player : chestLocation.getWorld().getPlayers()) {
            if (player.getLocation().distance(itemLocation) > notificationRadius) {
                continue;
            }

            UUID playerId = player.getUniqueId();
            
            // Verifica se deve enviar notificação (anti-spam)
            if (shouldNotifyPlayer(chestKey, playerId, material, currentTime, duplicateDelay)) {
                sendNotification(player, chest, material);
                updateNotificationCache(chestKey, playerId, material, currentTime);
            }
        }
    }

    private boolean shouldNotifyPlayer(String chestKey, UUID playerId, Material material, long currentTime, long delay) {
        Map<UUID, Map<Material, Long>> chestCache = notificationCache.get(chestKey);
        if (chestCache == null) {
            return true;
        }

        Map<Material, Long> playerCache = chestCache.get(playerId);
        if (playerCache == null) {
            return true;
        }

        Long lastNotification = playerCache.get(material);
        if (lastNotification == null) {
            return true;
        }

        return (currentTime - lastNotification) >= delay;
    }

    private void updateNotificationCache(String chestKey, UUID playerId, Material material, long time) {
        notificationCache
            .computeIfAbsent(chestKey, k -> new ConcurrentHashMap<>())
            .computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
            .put(material, time);
    }

    private void sendNotification(Player player, Chest chest, Material material) {
        String ownerName = chest.getPlacer() != null ? chest.getPlacer().getName() : null;
        String message;

        if (ownerName != null) {
            message = plugin.getSettings().suctionNotificationMessage
                .replace("{material}", material.name())
                .replace("{owner}", ownerName);
        } else {
            message = plugin.getSettings().suctionNotificationMessageNoOwner
                .replace("{material}", material.name());
        }

        player.sendMessage(ChatColor.translateAlternateColorCodes('&', message));
    }

    private String locationToKey(Location location) {
        return location.getWorld().getName() + ":" + 
               location.getBlockX() + ":" + 
               location.getBlockY() + ":" + 
               location.getBlockZ();
    }

    // Limpar cache periodicamente para evitar memory leak
    public void cleanCache() {
        long currentTime = System.currentTimeMillis();
        long maxAge = plugin.getSettings().suctionNotificationDuplicateDelay * 2;

        notificationCache.entrySet().removeIf(chestEntry -> {
            chestEntry.getValue().entrySet().removeIf(playerEntry -> {
                playerEntry.getValue().entrySet().removeIf(materialEntry -> 
                    (currentTime - materialEntry.getValue()) > maxAge
                );
                return playerEntry.getValue().isEmpty();
            });
            return chestEntry.getValue().isEmpty();
        });
    }
}
