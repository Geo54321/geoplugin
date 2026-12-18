package com.geoderp.geoplugin.Commands;

import java.util.ArrayList;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import com.geoderp.geoplugin.Utility.NotesDatabase;
import com.geoderp.geoplugin.Utility.UUIDParser;

public class RecentPlayers implements CommandExecutor {
    public NotesDatabase dbObj;
    
    public RecentPlayers(NotesDatabase dbObj) {
        this.dbObj = dbObj;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender.hasPermission("GeoPlugin.command.recentPlayers")) {
            if (args.length == 0) {
                // Check recent
                message(sender, "§5--- Recent Players ---");
                viewRecentPlayers(sender);
            }
            else if (args.length == 1 && args[0].equals("clear")) {
                // Clear recent
                dbObj.clearRecentPlayers();
                message(sender, "§aSuccessfully cleared recent players table.");
            }
            else {
                // Invalid args
                return false;
            }
            
        }
        else {
            sender.sendMessage("§cSorry but you do not have permission to use /recentplayers.");
        }

        return true;
    }

    @SuppressWarnings("deprecation")
    public void viewRecentPlayers(CommandSender sender) {
        ArrayList<String> recentUUIDs = dbObj.getRecentPlayers();
        for (String player : recentUUIDs) {
            String actualUsername = UUIDParser.getUsername(player);

            message(sender, "§5- " + actualUsername);
        }
    }

    public void message(CommandSender sender, String message) {
        if(sender instanceof Player) {
            Player player = (Player) sender;
            player.sendMessage(message);
        }
        else if(sender instanceof ConsoleCommandSender) {
            Bukkit.getServer().getConsoleSender().sendMessage(message);
        }
    }
}
