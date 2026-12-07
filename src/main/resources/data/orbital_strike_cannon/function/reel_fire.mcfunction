# Fire only on reel-in, and only if the player still holds the exact rod that armed the shot.
# If the player has changed rods or switched items, the shot is canceled and the stage tags are removed.
execute if entity @s[tag=osc_stage_nuke] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Nuke Shot"}] run function orbital_strike_cannon:payload/raycast/nuke_raycast_power_1/spawn_armor_stand
execute if entity @s[tag=osc_stage_nuke] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Nuke Shot"}] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Nuke Shot"}] 1
execute if entity @s[tag=osc_stage_stab] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Stab Shot"}] run function orbital_strike_cannon:payload/raycast/stab_raycast_power_1/spawn_armor_stand
execute if entity @s[tag=osc_stage_stab] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Stab Shot"}] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Stab Shot"}] 1

execute if entity @s[tag=osc_stage_lawnuke] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Law-Nuke Shot"}] run function orbital_strike_cannon:payload/raycast/lawnuke_raycast/spawn_armor_stand
execute if entity @s[tag=osc_stage_lawnuke] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Law-Nuke Shot"}] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Law-Nuke Shot"}] 1

execute if entity @s[tag=osc_stage_wither] if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Wither Nuke Shot"}] run function orbital_strike_cannon:payload/raycast/wither_nuke_raycast/spawn_armor_stand
execute if entity @s[tag=osc_stage_wither] if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Wither Nuke Shot"}] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Wither Nuke Shot"}] 1

execute if entity @s[tag=osc_stage_wolf] if dimension minecraft:overworld if items entity @s weapon fishing_rod[custom_data={wolf_cannon:1010},custom_name={text:"Wolf Rod"}] run function orbital_strike_cannon:payload/spawn_wolf
execute if entity @s[tag=osc_stage_wolf] if dimension minecraft:overworld if items entity @s weapon fishing_rod[custom_data={wolf_cannon:1010},custom_name={text:"Wolf Rod"}] run clear @s minecraft:fishing_rod[custom_data={wolf_cannon:1010},custom_name={text:"Wolf Rod"}] 1

execute if entity @s[tag=osc_stage_arrow] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Arrow Shot"}] run function orbital_strike_cannon:payload/raycast/arrow_raycast/spawn_armor_stand
execute if entity @s[tag=osc_stage_arrow] if dimension minecraft:overworld if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Arrow Shot"}] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Arrow Shot"}] 1

# Remove the stage tags from the player to prevent them from being affected by future commands
tag @s remove osc_stage_nuke
tag @s remove osc_stage_stab
tag @s remove osc_stage_lawnuke
tag @s remove osc_stage_wither
tag @s remove osc_stage_wolf
tag @s remove osc_stage_arrow
tag @s remove osc_pending_nuke
tag @s remove osc_pending_stab
tag @s remove osc_pending_lawnuke
tag @s remove osc_pending_wither
tag @s remove osc_pending_wolf
tag @s remove osc_pending_arrow
