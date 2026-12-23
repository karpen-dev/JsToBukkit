## Javascript to bukkit plugin

[![Licence](https://img.shields.io/github/license/Ileriayo/markdown-badges?style=for-the-badge)](./LICENSE)
[![Github-sponsors](https://img.shields.io/badge/sponsor-%2330363D.svg?style=for-the-badge&logo=GitHub-Sponsors&logoColor=#EA4AAA)](https://github.com/sponsors/karpen-dev)

Run JavaScript files as Bukkit/Spigot plugins (Rhino, ES6 subset).

**[Example plugin](https://github.com/karpen-dev/SimpleWeather/)**

### How scripts work
* Every `*.js` file directly in the plugin folder is a script and a CommonJS module.
  `module`, `exports`, `require`, `__filename` and `__dirname` exist as in Node.
* Before your script runs, `init.js` (bundled in the jar) builds the API for it, so these are
  always available without importing anything: `plugin`, `server`, `logger`, `console`,
  `onEvent`, `onCommand`, `setTimeout`, `setInterval`, `setImmediate`, `clearTimeout`,
  `clearInterval`, and the Java classes `Bukkit`, `ChatColor`, `Material`, `Sound`, `Particle`,
  `GameMode`, `Location`, `EntityType`, `ItemStack`, `Vector`, `PotionEffect`, `PotionEffectType`.
* `require('plugin')` and `require('bukkit')` return the same `plugin` object.
* `require('./lib/util')` loads your own modules (`.js`, `.json`, `index.js`), relative to the
  requiring file and limited to the plugin folder. Put shared code in sub folders, because every
  `.js` file in the top folder is started as a script.
* Everything a script registers (events, commands, timers) is removed when it is unloaded, so
  `/js reloadscript` never leaves duplicates behind.
* All Bukkit/Java classes are reachable: `plugin.type("org.bukkit.Material")`, or `Packages.org.bukkit...`.

### Lifecycle
Use any of these (all work, a function runs once):
```javascript
plugin.onEnable(function () { ... });      // after the script has loaded
plugin.onDisable(function () { ... });     // on unload, /js reload, server stop

module.exports = { onEnable() {...}, onDisable() {...} };   // exported hooks
function onEnable() {}  function onDisable() {}             // top level functions
```
Functions declared inside an IIFE are private and are not seen by the plugin.

### Example
```javascript
const plugin = require('plugin');

plugin.onEvent("PlayerJoinEvent", function (event) {
    const player = event.getPlayer();
    player.sendMessage(plugin.color("&aWelcome to the server!"));
    player.teleport(player.getLocation().add(0, 5, 0));
});

// any Bukkit event, by simple name or full class name; optional priority / ignoreCancelled
plugin.onEvent("BlockBreakEvent", function (event) {
    if (event.getBlock().getType() == Material.BEDROCK) event.setCancelled(true);
}, { priority: "HIGH", ignoreCancelled: true });

plugin.onCommand("testjs", function (cmd) {
    cmd.sender.sendMessage("JS command works! " + cmd.args.join(" "));
    return true;                          // return false to show the usage
}, {
    description: "Test command", usage: "/testjs [text]", permission: "my.perm",
    aliases: ["tjs"],
    tabComplete: function (cmd) { return ["hello", "world"]; }
});

plugin.onEnable(function () {
    plugin.logger.info("Script enabled");
    setInterval(function () { plugin.logger.info("tick"); }, 60000);   // 50 ms = 1 server tick
});

plugin.onDisable(function () { plugin.logger.info("Script disabled"); });
```
A bigger version is written to `plugins/JsToBukkit/examples/example.js` on first start.

### API reference (`plugin`)
| | |
|---|---|
| `onEvent(name, fn, {priority, ignoreCancelled})` | listen to a Bukkit event |
| `onCommand(name, fn, {description, usage, permission, aliases, tabComplete})` | register a command; `fn(cmd)` gets `{sender, player, command, label, name, args}` |
| `onEnable(fn)` / `onDisable(fn)` | lifecycle hooks |
| `runTask / runTaskAsync / runTaskLater(fn, ticks) / runTaskTimer(fn, delay, period) / cancelTask(id)` | Bukkit scheduler |
| `setTimeout / setInterval / setImmediate / clear*` | Node style timers |
| `logger.info/warning/severe`, `console.log/warn/error` | logging, prefixed with the script name |
| `server`, `getPlayer(name)`, `getOnlinePlayers()`, `broadcast(msg)`, `dispatchCommand(cmd)`, `color(text)`, `type(className)` | Bukkit helpers |
| `exists / readFile / writeFile / readJSON / writeJSON` | files inside the plugin folder |
| `name`, `dataFolder` | script file name, plugin folder path |

### Commands (permission `jstobukkit.*`)
`/js reload` - reload config and all scripts  
`/js reloadscript <script>` - reload one script  
`/js load <script>` / `/js unload <script>` / `/js list`

### TypeScript
`ts/` contains typings for this API. `cd ts && npm install && npm run build` compiles
`ts/test/simpleplugin.ts` to `ts/dist/simpleplugin.js`; copy it into the plugin folder.
Compile with target ES5 (Rhino does not support classes, async or modules).

### Notes
Scripts are trusted server code: they can use any Java class. Rhino runs scripts one at a time
(a lock is held while JS runs), so scripts are safe to use from async events but heavy work should
not run on the main thread.
