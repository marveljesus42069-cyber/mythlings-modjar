execute if block ^ ^ ^0.5 #orbital_strike_cannon:raycast_ignored run function orbital_strike_cannon:payload/raycast/stab_raycast_power_1/find_block_step
execute unless block ^ ^ ^0.5 #orbital_strike_cannon:raycast_ignored run summon minecraft:marker ^ ^ ^0.5 {NoGravity:1b,Invisible:0b,Marker:0b,Tags:["stab1"]}
execute unless block ^ ^ ^0.5 #orbital_strike_cannon:raycast_ignored run function orbital_strike_cannon:payload/raycast/stab_raycast_power_1/run_stab
