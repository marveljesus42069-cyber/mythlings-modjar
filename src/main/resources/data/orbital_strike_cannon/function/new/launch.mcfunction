# Raycast from the eyes to the first non-ignored block, then fire the payload there.
scoreboard players set #steps osc_new_id 0
scoreboard players set #hit osc_new_id 0
execute as @s at @s anchored eyes run function orbital_strike_cannon:new/find_block
execute if score #hit osc_new_id matches 1 run function orbital_strike_cannon:new/consume
scoreboard players reset #steps osc_new_id
scoreboard players reset #hit osc_new_id
