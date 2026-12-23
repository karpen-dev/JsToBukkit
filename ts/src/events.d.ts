interface PlayerJoinEvent extends BukkitEvent {
    getPlayer(): BukkitPlayer;
    setJoinMessage(message: string | null): void;
}

interface PlayerQuitEvent extends BukkitEvent {
    getPlayer(): BukkitPlayer;
    setQuitMessage(message: string | null): void;
}

interface PlayerMoveEvent extends BukkitEvent, BukkitCancellable {
    getPlayer(): BukkitPlayer;
    getFrom(): BukkitLocation;
    getTo(): BukkitLocation | null;
}

interface PlayerInteractEvent extends BukkitEvent, BukkitCancellable {
    getPlayer(): BukkitPlayer;
}

interface BlockBreakEvent extends BukkitEvent, BukkitCancellable {
    getPlayer(): BukkitPlayer;
    getBlock(): BukkitBlock;
}

interface BlockPlaceEvent extends BukkitEvent, BukkitCancellable {
    getPlayer(): BukkitPlayer;
    getBlock(): BukkitBlock;
}

interface EntityDamageEvent extends BukkitEvent, BukkitCancellable {
    getEntity(): BukkitEntity;
    getDamage(): number;
    setDamage(damage: number): void;
}

interface InventoryClickEvent extends BukkitEvent, BukkitCancellable {
    getWhoClicked(): BukkitPlayer;
}

interface BukkitEventMap {
    PlayerJoinEvent: PlayerJoinEvent;
    PlayerQuitEvent: PlayerQuitEvent;
    PlayerMoveEvent: PlayerMoveEvent;
    PlayerInteractEvent: PlayerInteractEvent;
    BlockBreakEvent: BlockBreakEvent;
    BlockPlaceEvent: BlockPlaceEvent;
    EntityDamageEvent: EntityDamageEvent;
    InventoryClickEvent: InventoryClickEvent;
}
