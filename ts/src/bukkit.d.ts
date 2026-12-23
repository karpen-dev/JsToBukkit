interface JavaCollection<T> {
    size(): number;
    isEmpty(): boolean;
    iterator(): { hasNext(): boolean; next(): T };
    contains(value: T): boolean;
}

interface BukkitServer {
    getVersion(): string;
    getName(): string;
    getOnlinePlayers(): JavaCollection<BukkitPlayer>;
    getWorld(name: string): BukkitWorld | null;
    getPlayerExact(name: string): BukkitPlayer | null;
    broadcastMessage(message: string): number;
    dispatchCommand(sender: BukkitCommandSender, command: string): boolean;
    getConsoleSender(): BukkitCommandSender;
}

interface BukkitWorld {
    getName(): string;
    getPlayers(): JavaCollection<BukkitPlayer>;
}

interface BukkitEntity {
    getLocation(): BukkitLocation;
    setCustomName(name: string): void;
    remove(): void;
}

interface BukkitCommandSender {
    sendMessage(message: string): void;
    getName(): string;
    hasPermission(permission: string): boolean;
}

interface BukkitPlayer extends BukkitCommandSender, BukkitEntity {
    getUniqueId(): any;
    teleport(location: BukkitLocation): boolean;
}

interface BukkitLocation {
    getX(): number;
    getY(): number;
    getZ(): number;
    getWorld(): BukkitWorld;
    add(x: number, y: number, z: number): BukkitLocation;
}

interface BukkitBlock {
    getType(): any;
    getLocation(): BukkitLocation;
}

interface BukkitEvent {
    getEventName(): string;
}

interface BukkitCancellable {
    isCancelled(): boolean;
    setCancelled(cancel: boolean): void;
}

interface BukkitLogger {
    info(message: any): void;
    warning(message: any): void;
    severe(message: any): void;
}

interface ScriptConsole {
    log(message: any): void;
    info(message: any): void;
    debug(message: any): void;
    warn(message: any): void;
    error(message: any): void;
}
