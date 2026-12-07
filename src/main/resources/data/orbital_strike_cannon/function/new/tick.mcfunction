# Own tick loop for the new orbital rods (independent of the original tick/setup).
tag @a remove osc_new_bobber
execute as @e[type=fishing_bobber] on origin run tag @s add osc_new_bobber
execute as @e[type=fishing_bobber,tag=!osc_new_seen] run function orbital_strike_cannon:new/setup
execute as @a[tag=osc_stage_new,tag=!osc_new_bobber] run function orbital_strike_cannon:new/reel
