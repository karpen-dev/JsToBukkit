(function() {
    const plugin = require('plugin');

    plugin.onEvent("PlayerJoinEvent", (event) => {
        const player = event.getPlayer();
        player.sendMessage("Welcome to server!");
        player.teleport(player.getLocation().add(0, 5, 0));
    });

    plugin.onCommand("testjs", (cmd) => {
        cmd.sender.sendMessage("JS command works!");
        return true;
    });

    function onEnable() {
        plugin.logger.info("Script enabled");
    }

    function onDisable() {
        plugin.logger.info("Script disabled");
    }
})();