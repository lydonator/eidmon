# Entity ID Monitor (eidmon)

A Fabric mod for monitoring and debugging Minecraft's internal Entity ID counter. Provides real-time visibility into entity creation rates, remaining IDs until overflow, and tools for investigating Entity ID Suppression.

## Features

### HUD Overlay
A persistent on-screen display showing:
- **Counter** — current value of the Entity ID counter
- **Remaining** — how many entity creations until the counter wraps to your configured threshold
- **Rate** — entities created per second (wall-clock time, unaffected by `/tick rate`)
- **ETA** — estimated time until threshold is reached at current rate
- **Mode** — `[SERVER]` or `[SINGLEPLAYER]`
- **Armed status** — `[ARMED]` or `[DISARMED]`

The HUD changes color as the counter approaches the threshold:
- **White** — normal operation
- **Yellow (pulsing)** — within alert distance (default: 1,000,000 remaining)
- **Red** — within warning distance (default: 10,000 remaining), with a center-screen warning

Toggle with **F9** (rebindable in Controls).

### Auto-Trigger
When armed, the mod automatically performs a **right-click (use action)** at the player's crosshair when the counter reaches the configured threshold. This is designed for AFK setups — aim at a lever to stop a chunk loader at the precise moment of overflow, then walk away.

1. Set your threshold: `/eidmon threshold <value>`
2. Aim your crosshair at a lever
3. Arm the trigger: `/eidmon enable`
4. The mod clicks the lever when the counter hits the threshold

A sound plays when entering alert range and when the trigger fires.

### Entity Listing
View all loaded entities sorted by ID with `/eidmon entities list`, or filter by type with `/eidmon entities list <type>`.

### Debug Mode
Toggle per-player debug output that logs every server-side entity creation to chat, showing entity type, assigned ID, and the current highest ID. Useful for understanding exactly what's being created and when.

### Server Sync
When installed on both client and server, the mod syncs the real `Entity.CURRENT_ID` value from the server to all connected clients each tick. This gives you the exact counter value, not an estimate.

If the server doesn't have the mod installed, the client falls back to estimating the counter from the highest entity ID it has observed.

## Commands

| Command | Description |
|---------|-------------|
| `/eidmon status` | Show counter, rate, ETA, armed status, and sync mode |
| `/eidmon enable` | Arm the auto-trigger |
| `/eidmon disable` | Disarm the auto-trigger |
| `/eidmon hud [on\|off]` | Toggle HUD overlay |
| `/eidmon threshold <value>` | Set the entity ID value at which the trigger fires (default: 0) |
| `/eidmon debug` | Toggle debug entity creation logging in chat |
| `/eidmon entities list [type]` | List loaded entities, optionally filtered by type |
| `/eidmon setcounter <value>` | Directly set the Entity ID counter (see warning below) |
| `/eidmon collide` | Set the counter so the next entity creation collides with the entity in your crosshair (see warning below) |

**Keybind:** Collide is also bound to **Mouse 4** by default (rebindable in Controls).

## Configuration

Available in the Mod Menu config screen (requires Cloth Config) or in `config/eidmon.json`:

| Setting | Default | Description |
|---------|---------|-------------|
| Enabled | `true` | Master on/off toggle |
| Show HUD | `true` | Toggle HUD overlay |
| Threshold | `0` | Entity ID value at which the trigger fires |
| Alert Distance | `1,000,000` | HUD turns yellow and plays a sound at this distance from threshold |
| Warning Distance | `10,000` | Center-screen crash warning appears at this distance from threshold |

## Installation

- **Client + Server** (recommended): Install on both for exact counter values and full command support. The server broadcasts the real Entity ID counter to all connected clients with the mod.
- **Client only**: Works in singleplayer with full functionality. On a dedicated server without the mod, the counter is estimated from observed entity IDs — monitoring works but `setcounter` and `collide` are disabled.

Requires [Fabric API](https://modrinth.com/mod/fabric-api). Optionally supports [Cloth Config](https://modrinth.com/mod/cloth-config) and [Mod Menu](https://modrinth.com/mod/modmenu) for the settings screen.

## Advanced Commands — Use At Your Own Risk

**`/eidmon setcounter` and `/eidmon collide` directly manipulate the server's internal Entity ID counter.** These commands exist for testing and experimenting with Entity ID Suppression. They require OP permissions on servers.

**If you don't know what Entity ID Suppression is, or what to expect from these commands, this mod is probably not for you.**

Misuse of these commands can cause:
- Entity ID collisions that crash the server
- Corrupted entity data that persists in saved chunks
- **Worlds that become unloadable or irrecoverable**

**Always back up your world before experimenting.** There is no undo. The monitoring and HUD features are completely safe to use — only `setcounter` and `collide` carry risk.

### A Note on the Auto-Trigger

The arm/disarm auto-trigger exists specifically to keep survival play mechanically vanilla. If you want to attempt Entity ID Suppression on a legitimate world, the mod never needs to touch server internals — it simply watches the counter and simulates a normal right-click at your crosshair when the threshold is reached, the same action you'd otherwise have to time by hand. The trigger is opt-in and the mod operates fully without ever arming it; `setcounter` and `collide` remain the escape hatch for testing and research, not the primary path.
