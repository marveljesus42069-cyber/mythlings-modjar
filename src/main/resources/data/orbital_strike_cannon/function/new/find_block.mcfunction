# Step the ray in 0.5 block increments (max 350 blocks).
scoreboard players add #steps osc_new_id 1
execute if score #steps osc_new_id matches ..700 if block ^ ^ ^0.5 #orbital_strike_cannon:raycast_ignored run function orbital_strike_cannon:new/find_block_step
execute if score #steps osc_new_id matches ..700 unless block ^ ^ ^0.5 #orbital_strike_cannon:raycast_ignored run function orbital_strike_cannon:new/hit
