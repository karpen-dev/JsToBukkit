/// <reference path="./bukkit.d.ts" />
/// <reference path="./events.d.ts" />

type EventPriorityName = "LOWEST" | "LOW" | "NORMAL" | "HIGH" | "HIGHEST" | "MONITOR";

interface EventOptions {
    priority?: EventPriorityName;
    ignoreCancelled?: boolean;
}

interface CommandInfo {
    sender: BukkitCommandSender;
    player: BukkitPlayer | null;
    command: any;
    label: string;
    name: string;
    args: string[];
}

interface CommandOptions {
    description?: string;
    usage?: string;
    permission?: string;
    aliases?: string[];
    tabComplete?: (cmd: CommandInfo) => string[];
}

interface JsToBukkitApi {
    readonly name: string;
    readonly dataFolder: string;
    readonly server: BukkitServer;
    readonly logger: BukkitLogger;
    readonly console: ScriptConsole;

    onEvent<K extends keyof BukkitEventMap>(eventName: K, callback: (event: BukkitEventMap[K]) => void, options?: EventOptions): JsToBukkitApi;
    onEvent(eventName: string, callback: (event: any) => void, options?: EventOptions): JsToBukkitApi;

    onCommand(name: string, callback: (cmd: CommandInfo) => boolean | void, options?: CommandOptions): JsToBukkitApi;

    onEnable(callback: () => void): JsToBukkitApi;
    onDisable(callback: () => void): JsToBukkitApi;

    runTask(callback: () => void): number;
    runTaskAsync(callback: () => void): number;
    runTaskLater(callback: () => void, ticks: number): number;
    runTaskTimer(callback: () => void, delayTicks: number, periodTicks: number): number;
    cancelTask(id: number): void;

    type(className: string): any;
    color(text: string): string;
    broadcast(text: string): void;
    dispatchCommand(command: string): boolean;
    getPlayer(name: string): BukkitPlayer | null;
    getOnlinePlayers(): BukkitPlayer[];

    exists(path: string): boolean;
    readFile(path: string): string;
    writeFile(path: string, text: string): void;
    readJSON<T>(path: string, fallback: T): T;
    writeJSON(path: string, value: any): void;
}

declare const plugin: JsToBukkitApi;
declare const server: BukkitServer;
declare const logger: BukkitLogger;
declare const console: ScriptConsole;
declare const onEvent: JsToBukkitApi["onEvent"];
declare const onCommand: JsToBukkitApi["onCommand"];

declare function setTimeout(callback: (...args: any[]) => void, ms?: number, ...args: any[]): number;
declare function setInterval(callback: (...args: any[]) => void, ms?: number, ...args: any[]): number;
declare function setImmediate(callback: (...args: any[]) => void, ...args: any[]): number;
declare function clearTimeout(id: number): void;
declare function clearInterval(id: number): void;
declare function clearImmediate(id: number): void;

declare const Bukkit: any;
declare const ChatColor: any;
declare const Material: any;
declare const Sound: any;
declare const Particle: any;
declare const GameMode: any;
declare const Location: any;
declare const EntityType: any;
declare const ItemStack: any;
declare const Vector: any;
declare const PotionEffect: any;
declare const PotionEffectType: any;

declare var module: { exports: any };
declare var exports: any;
declare function require(id: "plugin" | "bukkit"): JsToBukkitApi;
declare function require(id: string): any;
