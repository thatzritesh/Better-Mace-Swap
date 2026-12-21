# Better Mace Swap

*Formerly known as **BetterMaceSwap**.*

A client-side Fabric mod that automates mace PvP combat sequences — no manual hotkey juggling required. Focus on the fight, not the inventory.

> **90,000+ downloads on CurseForge** · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-mace-swap) · [Discord](https://discord.gg/4C6rwxVTyq)

**Minecraft 1.21.11** · Fabric · Client-side

---

## Features

**Combat**
- **Auto Attribute Swap** — swaps to mace after a sword/axe hit, swaps back after a configurable delay
- **Smart Switch** — Density when you are falling fast, Breach on jump hits and on the ground
- **Auto Stun Slam** — axe-stuns shields, mace slam follow-up. Stun Slam Speed slider (0 Unsafe, 1 Normal), separate With Mace / Without Mace delays and a Return Slot
- **Slot Input Interruption** — change slot yourself mid-combo and the mod backs off
- **Target filters** — choose Players and/or Mobs separately for combat and aim

**Spear**
- **Lunge Swap** — swaps to your lunge spear, swaps back automatically
- **Spear Reach Swap** — for targets past normal reach (over 3 blocks, up to 4.5), hits with the spear first, then the mace. Inside 3 blocks the normal attribute swap handles the hit
- **Double Pop** — while falling with a spear, follows the spear hit with a mace hit
- **Spear Stun Slam** — spear combos stun slam blocking targets, with their own delay slider

**Highlights**
- **Pearl and landing highlights** — marks where an opponent's pearl or fall will land, in colours you choose

**Pearl & Wind Charge**
- **Pearl Catch** — fires a Wind Charge after an Ender Pearl throw, with configurable catch delay, return angle and return slot. Does nothing without a wind charge. Holds your throw while wind charges are on cooldown
- **Experimental Pearl Catch** — simulates the pearl's flight to time the catch
- **Right-Click Wind Charge** — right-click with sword, axe or mace to fire a Wind Charge from your hotbar
- **Rocket Boost** — firework rockets work with the right-click boost
- **Auto Jump Wind Charge** — jumps and throws a Wind Charge when you look down at the ground
- **Auto Air Pots** — throws a Wind Charge after a splash potion thrown mid-air

**Life Saver**
- **Auto clutch** — arm it with a keybind, and your next damaging fall places water, cobweb, vines, slime, hay, honey or a wind charge for you, then swaps back
- **Snapping Mode** — Smooth or Instant camera turn for Pearl Catch

**Aim & Elytra**
- **Aim Assist** — smooth target tracking with adjustable speed, distance and target bone (Eye / Chest / Legs). Works while falling or always
- **Trigger Bot** — attacks when your crosshair is on a valid target while falling, up to 4 hits per fall by default (adjustable)
- **Auto Chestplate** — swaps elytra for a chestplate when a target is 4–5 blocks away, then back
- **Alien WC** — arm it with a keybind, smooth turn down, needs a wind charge, redirect angle and delay configurable

**Quality of life**
- **Quick Gear Up** — record up to 3 inventory kits, restore the best gear with one keybind (never drops items)
- **`/bms` commands** — toggle everything from chat with a clickable status screen
- **Mod Menu config** — tabbed screen with tooltips on every option
- Action bar messages for toggles and Gear Up

## Changelog

### 6.1.0

**Added**
- **Life Saver** (auto clutch): arm it with its keybind, and the next fall that would hurt places the best clutch item from your hotbar (water bucket, cobweb, twisting vines, slime, vines, wind charge, hay, honey), then swaps back. It clutches once per arm. Optional water pickup and wind charge clutch. `/bms misc life_saver`
- **Snapping Mode** (Smooth / Instant): Pearl Catch and Life Saver now turn your camera smoothly. Switch back to Instant any time. `/bms misc snap_mode`
- **Spear Stun Slam Delay**: Spear Reach Swap and Double Pop now stun slam blocking targets, with their own delay slider. `/bms spear stun_slam_delay`
- **With Mace / Without Mace** groups in the Stun Slam tab, each with its own delays
- New commands: every Stun Slam slider (`/bms stunslam speed`, `swap_back`, `no_mace_wait`, `no_mace_return`), and `arm` for Life Saver and Elytra Boost
- **Quick Gear Up combo**: hold the Gear Up key and press 1, 2 or 3 for that kit (a plain tap runs kit 1)
- Pearl Catch now holds your pearl throw while your wind charges are on cooldown, and throws it for you the moment they are ready
- **Slot Input Interruption** toggle (Misc, default on). On: changing hotbar slot yourself during a combo makes it back off and keep your slot. Off: combos ignore it and swap back as before. `/bms misc slot_interrupt`
- **Trigger Bot Max Hits Per Fall** slider (1 to 10, default 4). It used to stop after 2 hits per fall. `/bms aim triggerbot hits <n>`
- **Alien WC** now turns your view smoothly onto straight down before the throw (a tick or two at most). The redirect afterwards stays instant so the second charge keeps its timing

**Changed**
- **Stun Slam rewritten from scratch.** The mace hit now lands at the start of a tick for clean timing. **Stun Slam Speed**: 0 = Unsafe (same tick), 1 = Normal. At Normal the mod waits one extra tick if the target was just hurt, so its hit immunity does not eat the mace
- Extra clicks while a stun slam is running are ignored so they cannot land in the middle of it
- Double Pop now also swaps to the spear first on your hits, like Spear Reach Swap
- Lunge Swap backs off when a target is close to your crosshair, so it never steals a click meant for a hit. A spear click that hits nothing now lunges even while the spear is engaged
- Pearl Catch aims better on shallow pearl throws
- Option names tidied: Spear Reach Delay, Swap Delay, Catch Delay, Lunge Swap Delay, Boost Redirect Delay, Gear Up Delay Between Clicks
- New defaults: Attribute Swap Mode = Weapons Only, Aim Assist Speed 50, Stun Slam Speed 1 (Normal), Spear Stun Slam Delay 1
- **Smart Switch** uses Breach on jump hits and Density only when you are falling faster than 0.5 blocks per tick. Stun Slam now follows Smart Switch too
- **Pearl Catch** and **Alien WC** do nothing without a wind charge in your hotbar or off-hand: no camera turn, no message
- **Life Saver** no longer shows "no clutch item"
- **Spear Reach Swap only fires past normal reach.** A target within 3 blocks now gets the regular attribute swap, and the spear swap covers 3 to 4.5 blocks. Before, Spear Reach Swap took over every hit, which made the attribute swap look broken
- **Elytra Boost is now called Alien WC** (Mod Menu, `/bms misc alien_wc`, status, keybind name)
- **Alien WC and Life Saver can only be switched on or off in the Mod Menu.** Their on/off toggle, on and off commands and clickable status buttons are gone. The arm keybinds and `arm` commands stay

**Fixed**
- Switching slots by hand during a Spear Reach Swap or Double Pop no longer snaps you back to the spear. The combo backs off and keeps the slot you picked
- Same fix for **Attribute Swap**, **Stun Slam**, **Lunge Swap** and **Wind Charge** (right click, auto jump, Alien WC, Pearl Catch): if you switch slots while they are running, the swap back no longer yanks you to the old slot, and a wind throw you moved off is cancelled instead of using whatever you are holding
- Spear sometimes lunging instead of hitting

**Removed**
- Keybinds for Trigger Bot, Aim Mode, Spear Reach Swap, Double Pop, Quick Gear Up 2 and Quick Gear Up 3. Those features are still in Mod Menu and `/bms`, and Gear Up 2 and 3 now use hold + 2 or 3

**Heads up**
- The stun slam delay settings were reorganised, so Stun Slam Speed, Swap Back Delay and the No-Mace delays go back to their defaults once after updating. Everything else carries over

### 6.0.0

**Renamed:** BetterMaceSwap is now **Better Mace Swap**. The mod ID is unchanged, so your settings, keybinds and Gear Up kits carry over.

**Added**
- Spear Reach Swap and Double Pop (with Double Pop Auto Engage)
- Spear tab in Mod Menu, `/bms spear` commands and two spear toggle keybinds (unbound by default)
- Pearl highlight and landing highlight, with colour pickers
- Axe to Mace Delay and Without Mace: Swap Back Delay sliders

**Changed**
- Clearer names and tooltips for every delay slider
- Lunge Swap settings moved to the Spear tab
- Spear to Mace Delay is now 0-2 ticks (default 0)
- The Normal / Safe / Unsafe stun slam modes are replaced by the Axe to Mace Delay slider
- New defaults: Lunge Spear Hold 1, Without Mace: Wait After Axe 1, Return Slot off, Return Angle off, Elytra Boost on (saved settings are not overwritten)

**Fixed**
- Stun slam without a mace now swaps back correctly, even after a second click
- Lunge Swap no longer takes a click meant for a nearby target

## Installation

1. Install [Fabric Loader 0.18.4+](https://fabricmc.net/use/installer/)
2. Install **Fabric API**, **Cloth Config** and **Mod Menu**
3. Download the latest jar from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-mace-swap)
4. Drop it into `.minecraft/mods` and launch

## Commands

`/bms` (alias `/bettermaceswap`)

| Command | What it does |
| --- | --- |
| `/bms status` | Clickable category list: combat, aim, stunslam, pearl, misc, spear, all |
| `/bms menu` | Opens the config screen |
| `/bms menu <tab>` | Opens it on a tab: combat, aim, stunslam, pearl, misc, spear |
| `/bms combat <feature> [on/off/toggle]` | attributeswap, smartswitch, mace_mode, attribute_swap_mode, swap_back_ticks, target_players, target_mobs |
| `/bms stunslam <option>` | stun_slam, trigger_mode, return_slot, speed, swap_back, no_mace_wait, no_mace_return (the last four take a number of ticks) |
| `/bms pearl <option>` | pearl_catch, catch_delay, return_mode, snap_mode, experimental, return_angle |
| `/bms aim <option>` | aim_assist, bone, mode, triggerbot (on / off / toggle / hits), auto_chestplate, target_players, target_mobs |
| `/bms spear <option>` | reach_swap, reach_delay, double_pop, auto_engage, stun_slam_delay |
| `/bms misc <option>` | slot_interrupt, wind, rocketboost, autojump_wind, airpots, action_bar, highlight_pearl, highlight_landing, life_saver (arm / extras), alien_wc (arm / angle / ticks). Turn Life Saver and Alien WC on or off in the Mod Menu |
| `/bms misc record_inv_1..3` | Records your inventory as Gear Up kit 1–3 |
| `/bms misc gearup_1..3` | Restores Gear Up kit 1–3 |

## Keybinds

Find them in Minecraft Controls under **Better Mace Swap**.

| Action | Default |
| --- | --- |
| Toggle Auto Attribute Swap | B |
| Toggle Auto Stun Slam | V |
| Cycle Mace Mode (Density / Breach) | N |
| Toggle Aim Assist | Z |
| Toggle Lunge Swap | *unbound* |
| Toggle Pearl Catch | *unbound* |
| Arm Alien WC | *unbound* |
| Arm Life Saver | *unbound* |
| Quick Gear Up (hold + 1 / 2 / 3, tap = kit 1) | *unbound* |

Trigger Bot, Aim Mode, Spear Reach Swap and Double Pop have no keybind. Toggle them in Mod Menu or with `/bms`.

## Requirements

Minecraft 1.21.11 · Fabric Loader 0.18.4+ · Fabric API · Cloth Config · Mod Menu · Java 21+

## Building

```
gradlew build
```

## Support

Questions, bugs or suggestions? Join the [Discord](https://discord.gg/4C6rwxVTyq). Like the mod? [Ko-fi](https://ko-fi.com/thatzritesh)

## License

MIT — *Also check out [BetterPvPSprint](https://www.curseforge.com/minecraft/mc-mods/betterpvpsprint) — full sprint control for PvP.*


## Credits
The normal stun slam sequence (axe hit in the click, mace at the start of a tick, swing reset, slot sync) follows Mace Stun Slam 1.6.4 by Hamza Champion Gaming YT (MIT).
