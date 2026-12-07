# Orbital attack rods are only ARMED when cast. The payload is fired by reel_fire.mcfunction
# after the bobber disappears, and only if the same rod is still in the player's hand.
execute if dimension minecraft:overworld on origin if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Nuke Shot"}] run tag @s add osc_stage_nuke
execute if dimension minecraft:overworld on origin if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Stab Shot"}] run tag @s add osc_stage_stab
execute if dimension minecraft:overworld on origin if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Law-Nuke Shot"}] run tag @s add osc_stage_lawnuke
execute on origin if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Wither Nuke Shot"}] run tag @s add osc_stage_wither
execute if dimension minecraft:overworld on origin if items entity @s weapon fishing_rod[custom_data={wolf_cannon:1010},custom_name={text:"Wolf Rod"}] run tag @s add osc_stage_wolf
execute if dimension minecraft:overworld on origin if items entity @s weapon fishing_rod[damage=60,custom_data={Orbital_Cannon:1010},custom_name={text:"Arrow Shot"}] run tag @s add osc_stage_arrow


# Leowook Nuke Shot (code which makes the Leowook Nuke Shot fire a custom payload on cast, instead of on reel-in)
execute on origin if items entity @s weapon fishing_rod[custom_data={Leowook_Nuke:1010},custom_name={text:"Leowook Nuke Shot"}] at @s run function orbital_strike_cannon:payload/leowook_nuke

# Jaden Rod (code which maes the Jaden Rod fire a thunder strike on cast, instead of on reel-in)
execute on origin if items entity @s weapon fishing_rod[custom_data={Jaden:1010},custom_name={text:"Jaden_MAN Rod"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function jaden:jaden_thunder


# Stasis 1 (code which makes the Stasis Rod work)
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 1"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function stasistp:stasis_1_tp
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 1"}] at @s positioned ^ ^ ^10 positioned ~ ~16 ~ run function stasistp:stasis_1_tp


# Stasis 2 (code which makes the Stasis Rod work)
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 2"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function stasistp:stasis_2_tp
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 2"}] at @s positioned ^ ^ ^10 positioned ~ ~16 ~ run function stasistp:stasis_2_tp



# Stasis 3 (code which makes the Stasis Rod work)
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 3"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function stasistp:stasis_3_tp
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 3"}] at @s positioned ^ ^ ^10 positioned ~ ~16 ~ run function stasistp:stasis_3_tp


# Stasis 4 (code which makes the Stasis Rod work)
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 4"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function stasistp:stasis_4_tp
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 4"}] at @s positioned ^ ^ ^10 positioned ~ ~16 ~ run function stasistp:stasis_4_tp

# Stasis 5 (code which makes the Stasis Rod work)
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 5"}] at @s positioned ^ ^ ^10 if predicate {condition:"minecraft:location_check",predicate:{can_see_sky:1b}} positioned over world_surface positioned ~ ~16 ~ run function stasistp:stasis_5_tp
execute on origin if items entity @s weapon fishing_rod[custom_data={Stasis:1010},custom_name={text:"Stasis 5"}] at @s positioned ^ ^ ^10 positioned ~ ~16 ~ run function stasistp:stasis_5_tp
tag @s add spawned
