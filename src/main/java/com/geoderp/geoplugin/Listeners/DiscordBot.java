package com.geoderp.geoplugin.Listeners;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import com.geoderp.geoplugin.Utility.NotesDatabase;
import com.geoderp.geoplugin.Utility.UUIDParser;

import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;

public class DiscordBot extends ListenerAdapter {
    private String botChannel;
    private boolean channelCheck = true;
    private NotesDatabase dbObj;
    private final String discordPrefix = "DISCORD-";

    public DiscordBot(NotesDatabase dbObj, String botChannel) {
        this.dbObj = dbObj;
        this.botChannel = botChannel;
        if (this.botChannel.equals("-1")) {
            this.channelCheck = false;
        }
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        // Check if message is from a valid channel, and not from a bot
        MessageChannelUnion channel = event.getChannel();
        if (this.channelCheck && !channel.getId().equals(this.botChannel)) {
            return;
        }
        if (!channel.getType().equals(ChannelType.TEXT)) {
            return;
        }
        if (event.getAuthor().isBot()) {
            return;
        }

        TextChannel text = channel.asTextChannel();
        String author = event.getAuthor().getName();
        String messageContent = event.getMessage().getContentStripped();
        String[] splitMessage = messageContent.split(" ");
        String command = splitMessage[0];
        String[] args = Arrays.copyOfRange(splitMessage,1,splitMessage.length);

        if (command.equals("!note") || command.equals("!gnote") || command.equals("!notes") || command.equals("!gnotes")) {
            if (args.length > 0) {
                if (args.length > 1) {
                    if (args[0].equals("remove") || args[0].equals("delete")) {
                        message(text, "!!! WARNING !!! \n You cannot remove notes from discord, please get in-game or use console to remove notes.");
                    }
                    else {
                        addNote(text, author, args);
                    }
                }
                else {
                    if (args[0].equals("recent")) {
                        viewRecent(text);
                    }
                    else {
                        viewNotes(text, args[0]);
                    }
                }
            }
            else {
                viewRecent(text);
            }
        }
    }

    @SuppressWarnings("deprecation")
    public String getUUID(TextChannel text, String name) {
        String uuid = "";
        try {
            OfflinePlayer p = Bukkit.getOfflinePlayer(name);
            uuid = p.getUniqueId().toString();
        }
        catch (Exception e) {
            message(text, "!!! WARNING !!! \nInvalid player, make sure you typed the username correctly.");
        }
        return uuid;
    }

    public void addNote(TextChannel text, String sender, String[] args) {
        String note = "";
        LocalDate date = LocalDate.now();
        String dateString = date.toString();
        for(int g = 1; g < args.length; g++) {
            note += args[g].trim().strip() + " ";
        }
        String creator = discordPrefix + sender;
        String targetuuid = getUUID(text, args[0].trim().strip());
        if (!targetuuid.equals("")) {
            dbObj.insertNote(creator, dateString, targetuuid, note);
            int noteID = dbObj.selectID("notes", "creator", creator);
            message(text, "Note #" + noteID + " for "+ args[0].trim().strip() +" successfully created!");
        }
    }

    @SuppressWarnings("deprecation")
    public void viewNotes(TextChannel text, String player) {
        String uuid = getUUID(text, player);
        ArrayList<String[]> output = dbObj.selectAllNotes("target", uuid);

        String actualUsername = Bukkit.getOfflinePlayer(player).getName();

        if (actualUsername == null) {
            UUIDParser.getUsername(player);
        }

        String message = "# "+actualUsername+"'s notes";
        message += "\nFirst Joined Date: " + dbObj.getJoined(uuid);
        if(output.size() > 0) {
            for(int g = 0; g < output.size(); g++) {
                String creator = getCreator(output.get(g)[1]);
                String note = "\n**Note ID: " + output.get(g)[0] + " **\n" + 
                "Author: " + creator + "  Date: " + output.get(g)[2] + "\n" +
                "Note: " + output.get(g)[4];
                
                message += note;
            }
            
        }
        else {
            message += "\n**"+actualUsername+" has no notes yet. **";
        }
        message(text, message);
    }

    public void viewRecent(TextChannel text) {
        ArrayList<String[]> output = dbObj.selectRecentNotes();
        String message = "# 5 most recent notes";
        for(int g = output.size()-1; g >= 0; g--) {
            String creator = getCreator(output.get(g)[1]);
            String uuid = output.get(g)[3].trim().strip();
            String target = Bukkit.getOfflinePlayer(UUID.fromString(uuid)).getName();

            if (target == null) {
                target = UUIDParser.getUsername(uuid);
            }

            String note = "\n**Note ID: " + output.get(g)[0] + "**\n" + 
            "Player: " + target + "  Author: " + creator + "  Date: " + output.get(g)[2] + "\n" + 
            "Note: " + output.get(g)[4];

            message += note;
        }

        message(text,message);
    }

    public String getCreator(String creatorStr) {
        String uuid = creatorStr.trim().strip();
        if (uuid.equals("CONSOLE") || uuid.startsWith(discordPrefix)) {
            return uuid;
        }
        else if (Bukkit.getOfflinePlayer(UUID.fromString(uuid)).getName() != null) {
            return Bukkit.getOfflinePlayer(UUID.fromString(uuid)).getName();
        }
        else {
            return UUIDParser.getUsername(uuid);
        }
    }

    public void message(TextChannel text, String message) {
        text.sendMessage(message).queue();
    }
}
