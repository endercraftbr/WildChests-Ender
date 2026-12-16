package com.bgsoftware.wildchests.command.commands;

import com.bgsoftware.wildchests.Locale;
import com.bgsoftware.wildchests.WildChestsPlugin;
import com.bgsoftware.wildchests.command.ICommand;
import com.bgsoftware.wildchests.utils.BlockPosition;
import com.bgsoftware.wildchests.utils.WorldMigration;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CommandMigrate implements ICommand {

    private static final int MAX_LISTED_LOCATIONS = 20;

    @Override
    public String getLabel() {
        return "migrate";
    }

    @Override
    public String getUsage() {
        return "chests migrate [world] | <old-world> <new-world> [confirm]";
    }

    @Override
    public String getPermission() {
        return "wildchests.migrate";
    }

    @Override
    public String getDescription() {
        return "Migrate special chests from one world to another.";
    }

    @Override
    public int getMinArgs() {
        return 1;
    }

    @Override
    public int getMaxArgs() {
        return 4;
    }

    @Override
    public void perform(WildChestsPlugin plugin, CommandSender sender, String[] args) {
        if (args.length == 1) {
            listWorldCounts(plugin, sender);
            return;
        }

        if (args.length == 2) {
            listWorldLocations(plugin, sender, args[1]);
            return;
        }

        String fromWorld = args[1];
        String toWorld = args[2];

        if (fromWorld.equals(toWorld)) {
            Locale.MIGRATE_SAME_WORLD.send(sender);
            return;
        }

        if (Bukkit.getWorld(toWorld) == null) {
            Locale.MIGRATE_INVALID_WORLD.send(sender, toWorld);
            return;
        }

        boolean confirm = args.length == 4 && args[3].equalsIgnoreCase("confirm");
        if (args.length == 4 && !confirm) {
            Locale.COMMAND_USAGE.send(sender, getUsage());
            return;
        }

        WorldMigration.Result result = plugin.getChestsManager().migrateWorld(fromWorld, toWorld, !confirm);

        if (result.getMovedCount() == 0 && result.getSkippedCount() == 0) {
            Locale.MIGRATE_NONE.send(sender, fromWorld);
            listWorldCounts(plugin, sender);
            return;
        }

        if (confirm) {
            Locale.MIGRATE_SUCCESS.send(sender, result.getMovedCount(), fromWorld, toWorld, result.getSkippedCount());
        } else {
            Locale.MIGRATE_PREVIEW.send(sender, result.getMovedCount(), fromWorld, toWorld, result.getSkippedCount());
        }

        sendLocations(sender, result.getMoved(), toWorld);
    }

    @Override
    public List<String> tabComplete(WildChestsPlugin plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission(getPermission()) || args.length > 4) {
            return Collections.emptyList();
        }

        String prefix = args[args.length - 1];
        List<String> list = new LinkedList<>();

        if (args.length == 2) {
            for (String worldName : getSourceWorldNames(plugin)) {
                if (worldName.startsWith(prefix)) {
                    list.add(worldName);
                }
            }
        } else if (args.length == 3) {
            for (World world : Bukkit.getWorlds()) {
                if (world.getName().startsWith(prefix)) {
                    list.add(world.getName());
                }
            }
        } else if ("confirm".startsWith(prefix.toLowerCase())) {
            list.add("confirm");
        }

        return list;
    }

    private static void listWorldCounts(WildChestsPlugin plugin, CommandSender sender) {
        Map<String, Integer> counts = plugin.getChestsManager().getChestCountsByWorld();
        if (counts.isEmpty()) {
            Locale.MIGRATE_LIST_EMPTY.send(sender);
            return;
        }

        Locale.MIGRATE_LIST_HEADER.send(sender);
        counts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> Locale.MIGRATE_LIST_LINE.send(sender, entry.getKey(), entry.getValue()));
    }

    private static void listWorldLocations(WildChestsPlugin plugin, CommandSender sender, String worldName) {
        List<BlockPosition> positions = plugin.getChestsManager().getChestPositions(worldName);
        if (positions.isEmpty()) {
            Locale.MIGRATE_NONE.send(sender, worldName);
            listWorldCounts(plugin, sender);
            return;
        }

        Locale.MIGRATE_LOCATIONS_HEADER.send(sender, positions.size(), worldName);
        sendLocations(sender, positions, worldName);
    }

    private static void sendLocations(CommandSender sender, List<BlockPosition> positions, String worldName) {
        int shown = Math.min(positions.size(), MAX_LISTED_LOCATIONS);
        for (int i = 0; i < shown; i++) {
            Locale.MIGRATE_LOCATIONS_LINE.send(sender, positions.get(i).withWorld(worldName).serialize());
        }
        if (positions.size() > shown) {
            Locale.MIGRATE_LOCATIONS_MORE.send(sender, positions.size() - shown);
        }
    }

    private static Set<String> getSourceWorldNames(WildChestsPlugin plugin) {
        Set<String> worldNames = new LinkedHashSet<>(plugin.getChestsManager().getKnownWorldNames());
        for (World world : Bukkit.getWorlds()) {
            worldNames.add(world.getName());
        }
        return worldNames;
    }

}
