# This function is running every tick to check for the presence of fishing bobbers and manage the state of the orbital strike cannon.
tag @a remove osc_has_bobber
execute as @e[type=fishing_bobber] on origin run tag @s add osc_has_bobber

# setup mcfunction to see if player has used rod, and if they did then boom boom
execute as @e[type=fishing_bobber,tag=!spawned] run function orbital_strike_cannon:setup

# When the bobber disappears, fire only if the player is still holding the same rod.
# Switching to another item cancels the stage without consuming the rod.
execute as @a[tag=osc_stage_nuke,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire
execute as @a[tag=osc_stage_stab,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire
execute as @a[tag=osc_stage_lawnuke,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire
execute as @a[tag=osc_stage_wither,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire
execute as @a[tag=osc_stage_wolf,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire
execute as @a[tag=osc_stage_arrow,tag=!osc_has_bobber] run function orbital_strike_cannon:reel_fire


# Keep the dura at 4 so that it doesnt accidenly go below dura if attached to a entity or just went on ground and reeled idk bro that happens sometimes
execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Stab Shot"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Stab Shot",damage=60]

execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Nuke Shot"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Nuke Shot",damage=60]

execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Law-Nuke Shot"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Law-Nuke Shot",damage=60]

execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Wither Nuke Shot"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Wither Nuke Shot",damage=60]

execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Wolf Rod"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Wolf Rod",damage=60]

execute as @a if items entity @s weapon.mainhand minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},minecraft:custom_name="Arrow Shot"] run item replace entity @s weapon.mainhand with minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name="Arrow Shot",damage=60]