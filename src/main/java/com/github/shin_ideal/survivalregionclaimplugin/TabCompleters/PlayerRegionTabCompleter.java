/*
 * SurvivalRegionClaimPlugin, Claim Region with diamonds in Minecraft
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

package com.github.shin_ideal.survivalregionclaimplugin.TabCompleters;

import com.github.shin_ideal.survivalregionclaimplugin.CommandExecutors.PlayerRegionCommandExecutor;
import com.github.shin_ideal.survivalregionclaimplugin.Database.RegionDatabase;
import com.github.shin_ideal.survivalregionclaimplugin.SurvivalRegionClaimPlugin;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.managers.RegionManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class PlayerRegionTabCompleter implements TabCompleter {
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        final List<String> completions = new ArrayList<>();
        boolean isAdmin = sender.hasPermission(PlayerRegionCommandExecutor.ADMIN_PERMISSION);

        switch (args.length) {
            case 1:
                List<String> subCommands = new ArrayList<>(Arrays.asList("togglewand", "claim", "remove", "list", "checkprice", "memberlist", "addmember", "removemember"));
                if (isAdmin) {
                    subCommands.add("admin");
                }
                StringUtil.copyPartialMatches(args[0], subCommands, completions);
                return completions;
            case 2:
                if (isAdmin && args[0].equalsIgnoreCase("admin")) {
                    StringUtil.copyPartialMatches(args[1], Arrays.asList("add", "remove", "list"), completions);
                    return completions;
                }
                return null;
            case 3:
                if (isAdmin && args[0].equalsIgnoreCase("admin")) {
                    String action = args[1].toLowerCase(Locale.ROOT);
                    if (action.equals("list")) {
                        StringUtil.copyPartialMatches(args[2], getWorldNames(), completions);
                        return completions;
                    }
                    if (sender instanceof Player) {
                        Player player = (Player) sender;
                        World world = player.getWorld();
                        RegionDatabase regionDatabase = SurvivalRegionClaimPlugin.getInstance().getRegionDatabase();
                        if (action.equals("add")) {
                            RegionManager regionManager = WorldGuardPlugin.inst().getRegionManager(world);
                            if (regionManager == null) {
                                return Collections.emptyList();
                            }
                            try {
                                Set<String> claimedRegions = regionDatabase.getClaimedRegions(world.getName());
                                List<String> unregistered = new ArrayList<>();
                                for (String regionId : regionManager.getRegions().keySet()) {
                                    if (!claimedRegions.contains(regionId.toLowerCase(Locale.ROOT))) {
                                        unregistered.add(regionId);
                                    }
                                }
                                StringUtil.copyPartialMatches(args[2], unregistered, completions);
                            } catch (SQLException e) {
                                return Collections.emptyList();
                            }
                            return completions;
                        } else if (action.equals("remove")) {
                            try {
                                Set<String> claimedRegions = regionDatabase.getClaimedRegions(world.getName());
                                StringUtil.copyPartialMatches(args[2], claimedRegions, completions);
                            } catch (SQLException e) {
                                return Collections.emptyList();
                            }
                            return completions;
                        }
                    }
                    return Collections.emptyList();
                }
                return null;
            case 4:
                if (isAdmin && args[0].equalsIgnoreCase("admin")) {
                    String action = args[1].toLowerCase(Locale.ROOT);
                    if (action.equals("add") || action.equals("remove")) {
                        StringUtil.copyPartialMatches(args[3], getWorldNames(), completions);
                        return completions;
                    }
                }
                return null;
            default:
                return null;
        }
    }

    private List<String> getWorldNames() {
        List<String> worldNames = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            worldNames.add(world.getName());
        }
        return worldNames;
    }
}
