# Changelog

### Unreleased

**Added**
- **Slot Input Interruption** toggle (Misc, default on). On: changing hotbar slot yourself during a combo makes it back off and keep your slot. Off: combos ignore it and swap back as before. `/bms misc slot_interrupt`
- **Trigger Bot Max Hits Per Fall** slider (1 to 10, default 4). It used to stop after 2 hits per fall. `/bms aim triggerbot hits <n>`
- **Alien WC** now turns your view smoothly onto straight down before the throw (a tick or two at most). The redirect afterwards stays instant so the second charge keeps its timing

**Changed**
- **Spear Reach Swap only fires past normal reach.** A target within 3 blocks now gets the regular attribute swap, and the spear swap covers 3 to 4.5 blocks. Before, Spear Reach Swap took over every hit, which made the attribute swap look broken
- **Elytra Boost is now called Alien WC** (Mod Menu, `/bms misc alien_wc`, status, keybind name)
- **Alien WC and Life Saver can only be switched on or off in the Mod Menu.** Their on/off toggle, on and off commands and clickable status buttons are gone. The arm keybinds and `arm` commands stay

**Fixed**
- Switching slots by hand during a Spear Reach Swap or Double Pop no longer snaps you back to the spear. The combo backs off and keeps the slot you picked
- Same fix for **Attribute Swap**, **Stun Slam**, **Lunge Swap** and **Wind Charge** (right click, auto jump, Alien WC, Pearl Catch): if you switch slots while they are running, the swap back no longer yanks you to the old slot, and a wind throw you moved off is cancelled instead of using whatever you are holding

### 6.1.0

**Added**
- **Life Saver** (auto clutch): arm it with its keybind, and the next fall that would hurt places the best clutch item from your hotbar (water bucket, cobweb, twisting vines, slime, vines, wind charge, hay, honey), then swaps back. It clutches once per arm. Optional water pickup and wind charge clutch. `/bms misc life_saver`
- **Snapping Mode** (Smooth / Instant): Pearl Catch and Life Saver now turn your camera smoothly. Switch back to Instant any time. `/bms misc snap_mode`
- **Spear Stun Slam Delay**: Spear Reach Swap and Double Pop now stun slam blocking targets, with their own delay slider. `/bms spear stun_slam_delay`
- **With Mace / Without Mace** groups in the Stun Slam tab, each with its own delays
- New commands: every Stun Slam slider (`/bms stunslam speed`, `swap_back`, `no_mace_wait`, `no_mace_return`), and `arm` for Life Saver and Elytra Boost
- **Quick Gear Up combo**: hold the Gear Up key and press 1, 2 or 3 for that kit (a plain tap runs kit 1)
- Pearl Catch now holds your pearl throw while your wind charges are on cooldown, and throws it for you the moment they are ready

**Changed**
- **Stun Slam rewritten from scratch.** The mace hit now lands at the start of a tick for clean timing. **Stun Slam Speed**: 0 = Unsafe (same tick), 1 = Normal. At Normal the mod waits one extra tick if the target was just hurt, so its hit immunity does not eat the mace
- Extra clicks while a stun slam is running are ignored so they cannot land in the middle of it
- Double Pop now also swaps to the spear first on your hits, like Spear Reach Swap
- Lunge Swap backs off when a target is close to your crosshair, so it never steals a click meant for a hit. A spear click that hits nothing now lunges even while the spear is engaged
- Pearl Catch aims better on shallow pearl throws
- Option names tidied: Spear Reach Delay, Swap Delay, Catch Delay, Lunge Swap Delay, Boost Redirect Delay, Gear Up Delay Between Clicks
- New defaults: Attribute Swap Mode = Weapons Only, Aim Assist Speed 50, Stun Slam Speed 1 (Normal), Spear Stun Slam Delay 1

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
