// Example JsToBukkit script. Copy it to the plugin folder (next to config.yml) to use it:
//   plugins/JsToBukkit/example.js
// Then run /js reloadscript example.js
//
// Every script is a CommonJS module. These are available without importing anything:
//   plugin, server, logger, console, onEvent, onCommand, setTimeout, setInterval,
//   Bukkit, Material, ChatColor, Sound, ...
// require('plugin') (or require('bukkit')) returns the same plugin object.

const plugin = require('plugin');

plugin.onEvent("PlayerJoinEvent", function (event) {
    const player = event.getPlayer();
    player.sendMessage(plugin.color("&aWelcome to the server, " + player.getName() + "!"));
});

// Optional third argument: priority / ignoreCancelled
plugin.onEvent("BlockBreakEvent", function (event) {
    if (event.getBlock().getType() == Material.BEDROCK) {
        event.setCancelled(true);
    }
}, { priority: "HIGH", ignoreCancelled: true });

plugin.onCommand("testjs", function (cmd) {
    cmd.sender.sendMessage("JS command works! args: " + cmd.args.join(" "));
    return true;
}, {
    description: "Test command from JavaScript",
    usage: "/testjs [text]",
    aliases: ["tjs"],
    tabComplete: function (cmd) {
        return ["hello", "world"];
    }
});

// Runs after the script has been loaded
plugin.onEnable(function () {
    plugin.logger.info("Script enabled");
    setInterval(function () {
        plugin.logger.info("Players online: " + plugin.getOnlinePlayers().length);
    }, 60000);
});

// Runs when the script is unloaded (also on /js reload and server stop).
// Events, commands and timers are cleaned up automatically.
plugin.onDisable(function () {
    plugin.logger.info("Script disabled");
});
