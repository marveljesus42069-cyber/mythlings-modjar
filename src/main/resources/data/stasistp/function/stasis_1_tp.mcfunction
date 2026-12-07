summon minecraft:ender_pearl ~ -100 ~ {Motion:[0,1,0],Tags:[stasis1]}

execute in minecraft:overworld if items entity @s weapon minecraft:fishing_rod[minecraft:custom_data={Stasis:1010},custom_name={text:"Stasis 1"}] run execute as @s run data modify entity @e[type=minecraft:ender_pearl,tag=stasis1,limit=1,sort=nearest] Owner set from entity @s UUID

execute in minecraft:overworld run tp @e[type=minecraft:ender_pearl,tag=stasis1] ~ ~ ~