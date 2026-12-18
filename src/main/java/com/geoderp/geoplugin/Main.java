package com.geoderp.geoplugin;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import com.geoderp.geoplugin.Commands.*;
import com.geoderp.geoplugin.Listeners.*;
import com.geoderp.geoplugin.Utility.*;

import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;

import java.util.ArrayList;
import java.io.File;

public class Main extends JavaPlugin {
    public NotesDatabase notesDB;
    public XPDatabase xpDB;
    public FileConfiguration config = getConfig();
    
    @Override
    public void onEnable() {
        // Plugin Setup
        getLogger().info("Geo is here to break things.");
        File pluginDir = new File(getDataFolder() + "/");
        if(!pluginDir.exists()) {
            pluginDir.mkdir();
        }
        loadDefaultConfigFile();
        saveDefaultConfig();
        
        // Database setups
        notesDB = new NotesDatabase(this, "GeoDB.db");
        xpDB = new XPDatabase(this, "GeoXPDB.db");

        // GeoInfo Command
        this.getCommand("geoinfo").setExecutor(new GeoInfo());

        // Notes Module
        if (getConfig().getBoolean("modules.notes")) {
            this.getCommand("gnote").setExecutor(new GNote(notesDB));
            this.getCommand("recentplayers").setExecutor(new RecentPlayers(notesDB));
            getServer().getPluginManager().registerEvents(new LoginNote(notesDB, this), this);
        }

        // Playtime Module
        if (getConfig().getBoolean("modules.playtime")) {
            this.getCommand("playtime").setExecutor(new Playtime(notesDB));
            getServer().getPluginManager().registerEvents(new PlaytimeTracker(notesDB, this), this);
            this.getCommand("advanceserverversion").setExecutor(new AdvanceVersion(notesDB,xpDB));

            // 5-minute scheduler to update playtime
            new BukkitRunnable() {
                @Override
                public void run() {
                    updateAllPlaytimes();
                }
            }.runTaskTimer(this,0,60);
        }

        // XP Storage Module
        if (getConfig().getBoolean("modules.xp-storage")) {
            this.getCommand("geokeeper").setExecutor(new GeoKeeper(xpDB));
            getServer().getPluginManager().registerEvents(new DeathXP(xpDB, this), this);
            getServer().getPluginManager().registerEvents(new XPKeeperIntercept(), this);
        }

        // Chat Module
        if (getConfig().getBoolean("modules.chat-commands")) {
            this.getCommand("promotion").setExecutor(new Promotion());
        }

        // Discord Bot Module
        if (getConfig().getBoolean("modules.discord-bot")) {
            if (getConfig().getString("discord.token").equals("")) {
                getLogger().warning("No Discord Bot Token in config. GeoPlugin's discord bot will not function without a token.");
            } else {
                JDABuilder.createLight(getConfig().getString("discord.token"),GatewayIntent.GUILD_MESSAGES,GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(new DiscordBot(notesDB, getConfig().getString("discord.bot-channel")))
                .build();
            }
        }

        this.getCommand("geoplugin").setExecutor(new GeoPlugin(this));
    }
    
    @Override
    public void onDisable() {
        getLogger().info("Updating Playtime.");
        updateAllPlaytimes();

        getLogger().info("Been a pleasure. Truly.");
        notesDB.closeDatabase();
        xpDB.closeDatabase();
    }

    private void loadDefaultConfigFile() {
        ArrayList<String> header = new ArrayList<String>();
        header.add("GeoPlugin Config File");
        config.options().setHeader(header);

        config.addDefault("modules.notes", true);
        config.addDefault("modules.playtime", true);
        config.addDefault("modules.xp-storage", true);
        config.addDefault("modules.chat-commands", true);
        config.addDefault("modules.discord-bot", true);
        config.addDefault("options.login-notes", true);
        config.addDefault("options.login-playtime", true);
        config.addDefault("options.xp-store-on-death", true);
        config.addDefault("options.xp-death-percent-high", 1);
        config.addDefault("options.xp-death-percent-medium", 0.50);
        config.addDefault("options.xp-death-percent-low", 0.25);
        config.addDefault("discord.token", "");
        config.addDefault("discord.bot-channel", "-1");

        config.options().copyDefaults(true);
        saveConfig();
        reloadConfig();
    }

    private void updateAllPlaytimes() {
        for(Player player : Bukkit.getOnlinePlayers()) {
            String uuid = player.getUniqueId().toString();
            long now = System.currentTimeMillis();
            long then = notesDB.getPlaytime(uuid, "lastseen");

            notesDB.updatePlaytime(uuid, now-then, now);
        }
    }
}
