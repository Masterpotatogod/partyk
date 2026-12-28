# Couch Splitscreen (Minecraft Java 26.4.1, Fabric)

Needs Fabric Loader 0.20.1 or newer and Fabric API. Put both mods in your `mods` folder.

## How it works
Your game starts a second Minecraft for player 2 and places the two windows side by side.
Player 2 joins your world as a real player, so `/tp`, `/give`, `/msg` and so on work with their name.
One computer runs two games, so it needs enough RAM and graphics power for both.

## Setup (keyboard player, in chat)
1. Plug in the controller.
2. `/splitscreen name Alex_2`
3. Put a 64x64 skin PNG in `.minecraft/config/splitscreen-skins/`, then `/splitscreen skin alex.png`
   (a full file path also works, `none` removes it)
4. `/splitscreen model wide` or `slim`
5. Open a singleplayer world and type `/splitscreen start`
6. When the second window has loaded, click on your own window again.

Other commands: `/splitscreen stop`, `/splitscreen layout sidebyside|topbottom`,
`/splitscreen guestcommands true` (lets player 2 use cheat commands).

## Controller (Xbox button names)
| Button | In the world | In inventory and menus |
|---|---|---|
| Left stick | Move | Move cursor |
| Right stick | Look | Scroll |
| A | Jump | Left click (hold to drag) |
| B | Sneak (hold) | Close |
| X | Swap offhand | Right click |
| Y | Inventory | Shift click |
| RT / LT | Attack / Use | |
| RB / LB | Next / previous hotbar slot | |
| Left stick press | Sprint | |
| Right stick press | Pick block | |
| D-pad | Up: camera view, Down: drop | Move one slot |
| Back / Start | Player list / Pause | Start closes |

## Notes
- The skin shows on this computer. Other people who join over LAN see a default skin.
- Player 2 has no sound of their own, to avoid everything playing twice.
- There is no on-screen keyboard, so player 2 cannot type.
- If player 2 does not appear, look in `.minecraft/splitscreen-guest/guest-output.log`.
