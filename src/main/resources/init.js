(function (host, global) {

    function str(value) {
        return value === undefined ? "undefined" : String(value);
    }

    var logger = {
        info: function (message) { host.log("info", str(message)); },
        warning: function (message) { host.log("warning", str(message)); },
        severe: function (message) { host.log("severe", str(message)); }
    };

    var console = {
        log: logger.info,
        info: logger.info,
        debug: logger.info,
        warn: logger.warning,
        error: logger.severe
    };

    function toTicks(ms) {
        ms = Number(ms);
        return isNaN(ms) || ms < 0 ? 0 : Math.round(ms / 50);
    }

    function bind(fn, extra) {
        return function () { fn.apply(null, extra); };
    }

    function setTimeout(fn, ms) {
        return host.runTaskLater(bind(fn, Array.prototype.slice.call(arguments, 2)), toTicks(ms));
    }

    function setInterval(fn, ms) {
        var ticks = Math.max(1, toTicks(ms));
        return host.runTaskTimer(bind(fn, Array.prototype.slice.call(arguments, 2)), ticks, ticks);
    }

    function setImmediate(fn) {
        return host.runTask(bind(fn, Array.prototype.slice.call(arguments, 1)));
    }

    function clearTimer(id) {
        if (id !== undefined && id !== null) {
            host.cancelTask(id);
        }
    }

    var plugin = {
        name: String(host.scriptName()),
        dataFolder: String(host.dataFolder()),
        server: host.server(),
        logger: logger,
        console: console,

        onEvent: function (eventName, callback, options) {
            host.onEvent(eventName, callback, options || null);
            return plugin;
        },

        onCommand: function (name, callback, options) {
            host.onCommand(name, callback, options || null);
            return plugin;
        },

        onEnable: function (callback) { host.onEnable(callback); return plugin; },

        onDisable: function (callback) { host.onDisable(callback); return plugin; },

        runTask: function (fn) { return host.runTask(fn); },
        runTaskAsync: function (fn) { return host.runTaskAsync(fn); },
        runTaskLater: function (fn, ticks) { return host.runTaskLater(fn, ticks); },
        runTaskTimer: function (fn, delay, period) { return host.runTaskTimer(fn, delay, period); },
        cancelTask: function (id) { host.cancelTask(id); },

        type: function (className) { return host.type(className); },
        color: function (text) { return String(host.color(text)); },
        broadcast: function (text) { host.broadcast(text); },
        dispatchCommand: function (command) { return !!host.dispatchCommand(command); },
        getPlayer: function (name) { return host.getPlayer(name); },

        getOnlinePlayers: function () {
            var players = [];
            var it = host.server().getOnlinePlayers().iterator();
            while (it.hasNext()) {
                players.push(it.next());
            }
            return players;
        },

        exists: function (path) { return !!host.exists(path); },
        readFile: function (path) { return String(host.readFile(path)); },
        writeFile: function (path, text) { host.writeFile(path, text); },

        readJSON: function (path, fallback) {
            if (!host.exists(path)) { return fallback; }
            return JSON.parse(String(host.readFile(path)));
        },

        writeJSON: function (path, value) { host.writeFile(path, JSON.stringify(value, null, 2)); }
    };

    host.registerModule("plugin", plugin);
    host.registerModule("bukkit", plugin);
    host.registerModule("console", console);

    global.plugin = plugin;
    global.server = plugin.server;
    global.logger = logger;
    global.console = console;
    global.onEvent = plugin.onEvent;
    global.onCommand = plugin.onCommand;
    global.setTimeout = setTimeout;
    global.setInterval = setInterval;
    global.setImmediate = setImmediate;
    global.clearTimeout = clearTimer;
    global.clearInterval = clearTimer;
    global.clearImmediate = clearTimer;

    var classes = {
        Bukkit: "org.bukkit.Bukkit",
        ChatColor: "org.bukkit.ChatColor",
        Material: "org.bukkit.Material",
        Sound: "org.bukkit.Sound",
        Particle: "org.bukkit.Particle",
        GameMode: "org.bukkit.GameMode",
        Location: "org.bukkit.Location",
        EntityType: "org.bukkit.entity.EntityType",
        ItemStack: "org.bukkit.inventory.ItemStack",
        Vector: "org.bukkit.util.Vector",
        PotionEffect: "org.bukkit.potion.PotionEffect",
        PotionEffectType: "org.bukkit.potion.PotionEffectType"
    };

    for (var name in classes) {
        try {
            global[name] = host.type(classes[name]);
        } catch (e) {
        }
    }
})
