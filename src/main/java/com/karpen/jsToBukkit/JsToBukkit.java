package com.karpen.jsToBukkit;

import com.karpen.jsToBukkit.commands.Js;
import com.karpen.jsToBukkit.core.JsEnvironment;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

public final class JsToBukkit extends JavaPlugin {

    private JsEnvironment jsEnvironment;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        if (!new File(getDataFolder(), "examples/example.js").exists()) {
            saveResource("examples/example.js", false);
        }

        jsEnvironment = new JsEnvironment(this);

        Js mainCommand = new Js(this, jsEnvironment);
        PluginCommand command = getCommand("js");

        if (command != null) {
            command.setExecutor(mainCommand);
            command.setTabCompleter(mainCommand);
        }

        try {
            jsEnvironment.start();
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "Failed to start the JavaScript runtime", t);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (jsEnvironment != null) {
            jsEnvironment.shutdown();
        }
    }

    public String message(String key, String fallback) {
        return ChatColor.translateAlternateColorCodes('&', getConfig().getString("msg." + key, fallback));
    }
}
