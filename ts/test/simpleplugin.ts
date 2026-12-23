// Example TypeScript script. Build with `npm run build`, then copy dist/simpleplugin.js
// into plugins/JsToBukkit/ and run /js reloadscript simpleplugin.js

plugin.onEvent("PlayerJoinEvent", (event) => {
    const player = event.getPlayer();
    player.sendMessage(plugin.color("&aWelcome to the server, " + player.getName() + "!"));
});

plugin.onEvent("BlockBreakEvent", (event) => {
    if (event.getBlock().getType() == Material.BEDROCK) {
        event.setCancelled(true);
    }
}, { priority: "HIGH", ignoreCancelled: true });

plugin.onCommand("tsplugin", (cmd) => {
    cmd.sender.sendMessage("TypeScript command works! args: " + cmd.args.join(" "));
    return true;
}, {
    description: "Command from TypeScript",
    aliases: ["tsp"],
    tabComplete: (cmd) => ["hello", "world"]
});

plugin.onEnable(() => {
    logger.info("SimplePlugin enabled!");
});

plugin.onDisable(() => {
    logger.info("SimplePlugin disabled!");
});
