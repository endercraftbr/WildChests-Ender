package com.bgsoftware.wildchests.command.commands;

import com.bgsoftware.wildchests.Locale;
import com.bgsoftware.wildchests.WildChestsPlugin;
import com.bgsoftware.wildchests.api.objects.chests.Chest;
import com.bgsoftware.wildchests.command.ICommand;
import com.bgsoftware.wildchests.objects.chests.WChest;
import com.bgsoftware.wildchests.utils.BlockPosition;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class CommandHere implements ICommand {

    private static final Set<Material> TRANSPARENT_TYPES = createTransparentTypes();

    private static Set<Material> createTransparentTypes() {
        Set<Material> materialSet = EnumSet.noneOf(Material.class);
        for (Material material : Material.values()) {
            if (material.isTransparent())
                materialSet.add(material);
        }
        return materialSet;
    }

    @Override
    public String getLabel() {
        return "here";
    }

    @Override
    public String getUsage() {
        return "chests here";
    }

    @Override
    public String getPermission() {
        return "wildchests.migrate";
    }

    @Override
    public String getDescription() {
        return "Check if the looked-at chest is a special chest.";
    }

    @Override
    public int getMinArgs() {
        return 1;
    }

    @Override
    public int getMaxArgs() {
        return 1;
    }

    @Override
    public void perform(WildChestsPlugin plugin, CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            Locale.HERE_PLAYERS_ONLY.send(sender);
            return;
        }

        Player player = (Player) sender;
        String worldName = player.getWorld().getName();
        List<BlockPosition> worldChests = plugin.getChestsManager().getChestPositions(worldName);

        Locale.HERE_WORLD_COUNT.send(player, worldChests.size(), worldName);

        Block target = player.getTargetBlock(TRANSPARENT_TYPES, 8);
        if (target == null || target.getType() == Material.AIR) {
            Locale.HERE_NO_BLOCK.send(player);
        } else {
            Chest chest = plugin.getChestsManager().getChest(target.getLocation());
            if (chest == null) {
                Locale.HERE_NOT_WILD.send(player, target.getX(), target.getY(), target.getZ(), target.getType().name());
            } else {
                Locale.HERE_IS_WILD.send(player, chest.getData().getName(), chest.getChestType().name(),
                        ((WChest) chest).getBlockPosition().serialize());
            }
        }

        BlockPosition nearest = nearestChest(player.getLocation(), worldChests);
        if (nearest != null) {
            int distance = (int) Math.round(player.getLocation().distance(
                    new Location(player.getWorld(), nearest.getX() + 0.5, nearest.getY(), nearest.getZ() + 0.5)));
            Locale.HERE_NEAREST.send(player, nearest.serialize(), distance);
        }
    }

    @Override
    public List<String> tabComplete(WildChestsPlugin plugin, CommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    private static BlockPosition nearestChest(Location origin, List<BlockPosition> positions) {
        BlockPosition nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (BlockPosition position : positions) {
            double distance = origin.distanceSquared(new Location(origin.getWorld(),
                    position.getX() + 0.5, position.getY(), position.getZ() + 0.5));
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = position;
            }
        }

        return nearest;
    }

}
