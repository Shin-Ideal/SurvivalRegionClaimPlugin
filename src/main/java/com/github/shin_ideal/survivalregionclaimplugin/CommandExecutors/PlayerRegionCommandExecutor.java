/*
 * SurvivalRegionClaimPlugin, Claim Region with diamonds in Minecraft
 * Copyright (C) sk89q <http://www.sk89q.com>
 * Copyright (C) WorldEdit team and contributors
 * Copyright (C) WorldGuard team and contributors
 * Copyright (C) 2024  Shin-Ideal
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.shin_ideal.survivalregionclaimplugin.CommandExecutors;

import com.github.shin_ideal.survivalregionclaimplugin.Database.RegionDatabase;
import com.github.shin_ideal.survivalregionclaimplugin.Functions.PriceCalculatorFunction;
import com.github.shin_ideal.survivalregionclaimplugin.PlayerData;
import com.github.shin_ideal.survivalregionclaimplugin.SurvivalRegionClaimPlugin;
import com.sk89q.worldedit.BlockVector;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PlayerRegionCommandExecutor implements CommandExecutor {

    public static final String ADMIN_PERMISSION = "survivalregionclaimplugin.commands.playerregion.admin";

    private final SurvivalRegionClaimPlugin Instance;
    private final int LOCATIONYMIN;
    private final int LOCATIONYMAX;
    private final ItemStack DIAMONDMODEL;

    public PlayerRegionCommandExecutor() {
        Instance = SurvivalRegionClaimPlugin.getInstance();
        LOCATIONYMIN = 0;
        LOCATIONYMAX = 255;
        DIAMONDMODEL = new ItemStack(Material.DIAMOND);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("admin")) {
            return handleAdminCommand(sender, label, args);
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Player Only Command.");
            return false;
        }

        Player player = (Player) sender;
        PlayerData playerData = PlayerData.getPlayerData(player.getUniqueId());
        World world = player.getWorld();
        String worldName = world.getName();
        RegionManager regionManager = WorldGuardPlugin.inst().getRegionManager(world);
        if (regionManager == null) {
            sender.sendMessage(ChatColor.RED + "RegionManager not found for this world.");
            return false;
        }
        RegionDatabase regionDatabase = Instance.getRegionDatabase();

        int x, z;

        try {
            switch (args.length) {
                case 0:
                    sendHowToUseMessage(sender, label);
                    break;
                case 1:
                    switch (args[0]) {
                        case "togglewand":
                            playerData.setWandMode(!playerData.isWandMode());
                            sender.sendMessage(ChatColor.DARK_PURPLE + "WandMode is " + playerData.isWandMode());
                            if (playerData.isWandMode()) {
                                sender.sendMessage(ChatColor.DARK_GREEN + "Left/Right Click with " + Instance.getWandType().name() + ".");
                            }
                            break;
                        case "list":
                            Set<String> claimedRegions = regionDatabase.getClaimedRegions(worldName);
                            sender.sendMessage("====================");
                            sender.sendMessage(ChatColor.GOLD + "<" + player.getName() + " 's Regions>");
                            for (Map.Entry<String, ProtectedRegion> entry : regionManager.getRegions().entrySet()) {
                                if (claimedRegions.contains(entry.getKey().toLowerCase(Locale.ROOT))
                                        && entry.getValue().getOwners().contains(player.getUniqueId())) {
                                    sender.sendMessage(entry.getKey());
                                }
                            }
                            sender.sendMessage("====================");
                            break;
                        case "checkprice":
                            if (playerData.getPos(1) == null || playerData.getPos(2) == null) {
                                sender.sendMessage(ChatColor.RED + "Please Select Position.");
                                return false;
                            }
                            x = Math.abs(playerData.getPos(1).getBlockX() - playerData.getPos(2).getBlockX());
                            z = Math.abs(playerData.getPos(1).getBlockZ() - playerData.getPos(2).getBlockZ());
                            sender.sendMessage(ChatColor.GOLD + "Price:" + ChatColor.GREEN + PriceCalculatorFunction.getPrice(x, z) + ChatColor.GOLD + "diamonds");
                            break;
                        default:
                            sendHowToUseMessage(sender, label);
                            return false;
                    }
                    break;
                case 2:
                    switch (args[0]) {
                        case "claim":
                            if (Instance.getWorldBlackList().contains(worldName)) {
                                sender.sendMessage(ChatColor.RED + "Cannot claim in this world.");
                                return false;
                            }
                            Set<String> claimedRegions = regionDatabase.getClaimedRegions(worldName);
                            int regionCount = 0;
                            for (Map.Entry<String, ProtectedRegion> entry : regionManager.getRegions().entrySet()) {
                                if (claimedRegions.contains(entry.getKey().toLowerCase(Locale.ROOT))
                                        && entry.getValue().getOwners().contains(player.getUniqueId())) {
                                    regionCount++;
                                }
                            }
                            if (regionCount >= Instance.getRegionLimit()) {
                                sender.sendMessage(ChatColor.RED + "You have many regions.");
                                return false;
                            }
                            int diamondAmount = 0;
                            for (ItemStack item : player.getInventory().getContents()) {
                                if (DIAMONDMODEL.isSimilar(item)) {
                                    diamondAmount += item.getAmount();
                                }
                            }
                            if (playerData.getPos(1) == null || playerData.getPos(2) == null) {
                                sender.sendMessage(ChatColor.RED + "Please Select Position.");
                                return false;
                            }
                            if (regionManager.hasRegion(args[1])) {
                                sender.sendMessage(ChatColor.RED + "Cannot use this name.");
                                return false;
                            }
                            x = Math.abs(playerData.getPos(1).getBlockX() - playerData.getPos(2).getBlockX());
                            z = Math.abs(playerData.getPos(1).getBlockZ() - playerData.getPos(2).getBlockZ());
                            BlockVector pos1BlockVector = new BlockVector(playerData.getPos(1).getBlockX(), LOCATIONYMIN, playerData.getPos(1).getBlockZ());
                            BlockVector pos2BlockVector = new BlockVector(playerData.getPos(2).getBlockX(), LOCATIONYMAX, playerData.getPos(2).getBlockZ());
                            ProtectedRegion protectedRegion = new ProtectedCuboidRegion(args[1], pos1BlockVector, pos2BlockVector);
                            if (protectedRegion.getIntersectingRegions(regionManager.getRegions().values()).size() > 0) {
                                sender.sendMessage(ChatColor.RED + "Intersecting another region.");
                                return false;
                            }
                            int price = PriceCalculatorFunction.getPrice(x, z);
                            if (price > diamondAmount) {
                                sender.sendMessage(ChatColor.RED + "Not enough diamonds.");
                                return false;
                            }
                            if (!regionDatabase.addRegion(worldName, protectedRegion.getId())) {
                                sender.sendMessage(ChatColor.RED + "Cannot use this name.");
                                return false;
                            }
                            try {
                                player.getInventory().removeItem(new ItemStack(Material.DIAMOND, price));
                                protectedRegion.getOwners().addPlayer(player.getUniqueId());
                                regionManager.addRegion(protectedRegion);
                            } catch (RuntimeException e) {
                                regionDatabase.removeRegion(worldName, protectedRegion.getId());
                                throw e;
                            }
                            sender.sendMessage(ChatColor.DARK_PURPLE + "Claim Region.");
                            break;
                        case "remove":
                            ProtectedRegion removeTarget = getOwnedClaimedRegion(regionManager, regionDatabase, worldName, player, args[1]);
                            if (removeTarget == null) {
                                sender.sendMessage(ChatColor.RED + "Not Found Region.");
                                return false;
                            }
                            if (!regionDatabase.removeRegion(worldName, removeTarget.getId())) {
                                sender.sendMessage(ChatColor.RED + "Not Found Region.");
                                return false;
                            }
                            x = Math.abs(removeTarget.getMinimumPoint().getBlockX() - removeTarget.getMaximumPoint().getBlockX());
                            z = Math.abs(removeTarget.getMinimumPoint().getBlockZ() - removeTarget.getMaximumPoint().getBlockZ());
                            int returnAmount = PriceCalculatorFunction.getMultiplierPrice(x, z);
                            if (returnAmount > 0) {
                                player.getInventory().addItem(new ItemStack(Material.DIAMOND, returnAmount));
                            }
                            regionManager.removeRegion(removeTarget.getId());
                            sender.sendMessage(ChatColor.DARK_PURPLE + "Remove Region.");
                            break;
                        case "memberlist":
                            ProtectedRegion memberListTarget = getOwnedClaimedRegion(regionManager, regionDatabase, worldName, player, args[1]);
                            if (memberListTarget == null) {
                                sender.sendMessage(ChatColor.RED + "Not Found Region.");
                                return false;
                            }
                            sender.sendMessage("====================");
                            sender.sendMessage(ChatColor.GOLD + "<" + memberListTarget.getId() + " 's members>");
                            for (String name : memberListTarget.getMembers().getPlayers()) {
                                sender.sendMessage(name);
                            }
                            sender.sendMessage("====================");
                            break;
                        default:
                            sendHowToUseMessage(sender, label);
                            return false;
                    }
                    break;
                case 3:
                    switch (args[0]) {
                        case "addmember":
                            ProtectedRegion addMemberTarget = getOwnedClaimedRegion(regionManager, regionDatabase, worldName, player, args[1]);
                            if (addMemberTarget == null) {
                                sender.sendMessage(ChatColor.RED + "Not Found Region.");
                                return false;
                            }
                            if (addMemberTarget.getMembers().getPlayers().contains(args[2].toLowerCase(Locale.ROOT))) {
                                sender.sendMessage(ChatColor.RED + "Player already Member.");
                                return false;
                            }
                            addMemberTarget.getMembers().addPlayer(args[2]);
                            sender.sendMessage(ChatColor.DARK_PURPLE + "Add Member.");
                            break;
                        case "removemember":
                            ProtectedRegion removeMemberTarget = getOwnedClaimedRegion(regionManager, regionDatabase, worldName, player, args[1]);
                            if (removeMemberTarget == null) {
                                sender.sendMessage(ChatColor.RED + "Not Found Region.");
                                return false;
                            }
                            if (!removeMemberTarget.getMembers().getPlayers().contains(args[2].toLowerCase(Locale.ROOT))) {
                                sender.sendMessage(ChatColor.RED + "Member not found.");
                                return false;
                            }
                            removeMemberTarget.getMembers().removePlayer(args[2]);
                            sender.sendMessage(ChatColor.DARK_PURPLE + "Remove Member.");
                            break;
                        default:
                            sendHowToUseMessage(sender, label);
                            return false;
                    }
                    break;
                default:
                    sendHowToUseMessage(sender, label);
                    return false;
            }
        } catch (SQLException e) {
            Instance.getLogger().severe("Database error: " + e.getMessage());
            sender.sendMessage(ChatColor.RED + "Database error occurred.");
            return false;
        }
        return true;
    }

    private boolean handleAdminCommand(CommandSender sender, String label, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return false;
        }
        if (args.length < 2) {
            sendAdminHowToUseMessage(sender, label);
            return false;
        }

        RegionDatabase regionDatabase = Instance.getRegionDatabase();
        try {
            switch (args[1].toLowerCase(Locale.ROOT)) {
                case "add": {
                    if (args.length < 3 || args.length > 4) {
                        sendAdminHowToUseMessage(sender, label);
                        return false;
                    }
                    World world = resolveWorld(sender, args, 3);
                    if (world == null) {
                        return false;
                    }
                    RegionManager regionManager = WorldGuardPlugin.inst().getRegionManager(world);
                    if (regionManager == null) {
                        sender.sendMessage(ChatColor.RED + "RegionManager not found for world: " + world.getName());
                        return false;
                    }
                    String regionId = args[2];
                    if (!regionManager.hasRegion(regionId)) {
                        sender.sendMessage(ChatColor.RED + "Not Found Region in WorldGuard.");
                        return false;
                    }
                    ProtectedRegion region = regionManager.getRegion(regionId);
                    if (!regionDatabase.addRegion(world.getName(), region.getId())) {
                        sender.sendMessage(ChatColor.RED + "Region is already registered in database.");
                        return false;
                    }
                    sender.sendMessage(ChatColor.DARK_PURPLE + "Added region to database: " + region.getId() + " (" + world.getName() + ")");
                    return true;
                }
                case "remove": {
                    if (args.length < 3 || args.length > 4) {
                        sendAdminHowToUseMessage(sender, label);
                        return false;
                    }
                    World world = resolveWorld(sender, args, 3);
                    if (world == null) {
                        return false;
                    }
                    String regionId = args[2];
                    if (!regionDatabase.removeRegion(world.getName(), regionId)) {
                        sender.sendMessage(ChatColor.RED + "Region is not registered in database.");
                        return false;
                    }
                    sender.sendMessage(ChatColor.DARK_PURPLE + "Removed region from database: " + regionId.toLowerCase(Locale.ROOT) + " (" + world.getName() + ")");
                    return true;
                }
                case "list": {
                    if (args.length > 3) {
                        sendAdminHowToUseMessage(sender, label);
                        return false;
                    }
                    World world = resolveWorld(sender, args, 2);
                    if (world == null) {
                        return false;
                    }
                    Set<String> claimedRegions = regionDatabase.getClaimedRegions(world.getName());
                    RegionManager regionManager = WorldGuardPlugin.inst().getRegionManager(world);
                    sender.sendMessage("====================");
                    sender.sendMessage(ChatColor.GOLD + "<Registered Regions in " + world.getName() + ">");
                    for (String name : claimedRegions) {
                        if (regionManager != null && !regionManager.hasRegion(name)) {
                            sender.sendMessage(name + ChatColor.GRAY + " (missing in WorldGuard)");
                        } else {
                            sender.sendMessage(name);
                        }
                    }
                    sender.sendMessage("====================");
                    return true;
                }
                default:
                    sendAdminHowToUseMessage(sender, label);
                    return false;
            }
        } catch (SQLException e) {
            Instance.getLogger().severe("Database error: " + e.getMessage());
            sender.sendMessage(ChatColor.RED + "Database error occurred.");
            return false;
        }
    }

    private ProtectedRegion getOwnedClaimedRegion(RegionManager regionManager, RegionDatabase regionDatabase, String worldName, Player player, String regionId) throws SQLException {
        if (!regionManager.hasRegion(regionId)) {
            return null;
        }
        ProtectedRegion region = regionManager.getRegion(regionId);
        if (region == null || !region.getOwners().contains(player.getUniqueId())) {
            return null;
        }
        if (!regionDatabase.isClaimedRegion(worldName, region.getId())) {
            return null;
        }
        return region;
    }

    private World resolveWorld(CommandSender sender, String[] args, int worldArgIndex) {
        if (args.length > worldArgIndex) {
            World world = Bukkit.getWorld(args[worldArgIndex]);
            if (world == null) {
                sender.sendMessage(ChatColor.RED + "World not found: " + args[worldArgIndex]);
            }
            return world;
        }
        if (sender instanceof Player) {
            return ((Player) sender).getWorld();
        }
        sender.sendMessage(ChatColor.RED + "Please specify a world name.");
        return null;
    }

    private void sendHowToUseMessage(CommandSender sender, String label) {
        sender.sendMessage("/" + label + " togglewand");
        sender.sendMessage("/" + label + " claim <id>");
        sender.sendMessage("/" + label + " remove <id>");
        sender.sendMessage("/" + label + " list");
        sender.sendMessage("/" + label + " checkprice");
        sender.sendMessage("/" + label + " memberlist <id>");
        sender.sendMessage("/" + label + " addmember <id> <player>");
        sender.sendMessage("/" + label + " removemember <id> <player>");
        if (sender.hasPermission(ADMIN_PERMISSION)) {
            sendAdminHowToUseMessage(sender, label);
        }
    }

    private void sendAdminHowToUseMessage(CommandSender sender, String label) {
        sender.sendMessage("/" + label + " admin add <id> [world]");
        sender.sendMessage("/" + label + " admin remove <id> [world]");
        sender.sendMessage("/" + label + " admin list [world]");
    }
}
