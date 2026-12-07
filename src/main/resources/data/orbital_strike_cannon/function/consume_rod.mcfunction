# Consume the fishing rod that was used to fire the Orbital Strike Cannon
execute if entity @s[tag=osc_pending_nuke] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Nuke Shot"}] 1
execute if entity @s[tag=osc_pending_stab] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Stab Shot"}] 1
execute if entity @s[tag=osc_pending_lawnuke] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Law-Nuke Shot"}] 1
execute if entity @s[tag=osc_pending_wither] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Wither Nuke Shot"}] 1
execute if entity @s[tag=osc_pending_wolf] run clear @s minecraft:fishing_rod[custom_data={wolf_cannon:1010},custom_name={text:"Wolf Rod"}] 1
execute if entity @s[tag=osc_pending_arrow] run clear @s minecraft:fishing_rod[custom_data={Orbital_Cannon:1010},custom_name={text:"Arrow Shot"}] 1
execute at @s run playsound minecraft:item.shield.break master @a ~ ~ ~
execute at @s run particle item{item:"fishing_rod"} ^ ^1.5 ^0.5 0.2 .4 0.2 0 5 normal
tag @s remove osc_pending_nuke
tag @s remove osc_pending_stab
tag @s remove osc_pending_lawnuke
tag @s remove osc_pending_wither
tag @s remove osc_pending_wolf
tag @s remove osc_pending_arrow
