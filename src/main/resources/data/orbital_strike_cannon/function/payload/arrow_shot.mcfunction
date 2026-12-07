# 1. Check if you are in the Overworld. If not, return 0 and do nothing.
execute unless dimension minecraft:overworld run return 0

# 2. Particles and item breaking sound
execute at @s run playsound minecraft:item.shield.break master @a ~ ~ ~
execute at @s run particle item{item:"fishing_rod"} ^ ^1.5 ^0.5 0.2 .4 0.2 0 5 normal

# 3. Summon the arrows in a 5x5 grid, 70 blocks above the player, with a downward motion and damage of 70 and 80 to the arrows. The arrows are summoned in two layers, one at y=70 and one at y=70.5, to go through 1 totem.

summon arrow ~-2 ~70 ~-2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70 ~-1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70 ~0 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70 ~1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70 ~2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70 ~-2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70 ~-1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70 ~0 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70 ~1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70 ~2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70 ~-2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70 ~-1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70 ~0 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70 ~1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70 ~2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70 ~-2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70 ~-1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70 ~0 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70 ~1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70 ~2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70 ~-2 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70 ~-1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70 ~0 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70 ~1 {damage:70,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70 ~2 {damage:70,Motion:[0.0,-10.0,0.0]}



summon arrow ~-2 ~70.5 ~-2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70.5 ~-1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70.5 ~0 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70.5 ~1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-2 ~70.5 ~2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70.5 ~-2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70.5 ~-1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70.5 ~0 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70.5 ~1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~-1 ~70.5 ~2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70.5 ~-2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70.5 ~-1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70.5 ~0 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70.5 ~1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~0 ~70.5 ~2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70.5 ~-2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70.5 ~-1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70.5 ~0 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70.5 ~1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~1 ~70.5 ~2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70.5 ~-2 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70.5 ~-1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70.5 ~0 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70.5 ~1 {damage:80,Motion:[0.0,-10.0,0.0]}
summon arrow ~2 ~70.5 ~2 {damage:80,Motion:[0.0,-10.0,0.0]}