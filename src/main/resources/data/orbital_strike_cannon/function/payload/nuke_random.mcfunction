# 1. Add 1 to the score, which allows the next nuke variant to be selected.
scoreboard players add #roll osc_nuke_random 1

# Loop back to 0 after nuke_26
execute if score #roll osc_nuke_random matches 27.. run scoreboard players set #roll osc_nuke_random 0

# Run the function for the nuke variant based on the random number generated
execute if score #roll osc_nuke_random matches 0 run function orbital_strike_cannon:payload/nuke_variants/nuke_0
execute if score #roll osc_nuke_random matches 1 run function orbital_strike_cannon:payload/nuke_variants/nuke_1
execute if score #roll osc_nuke_random matches 2 run function orbital_strike_cannon:payload/nuke_variants/nuke_2
execute if score #roll osc_nuke_random matches 3 run function orbital_strike_cannon:payload/nuke_variants/nuke_3
execute if score #roll osc_nuke_random matches 4 run function orbital_strike_cannon:payload/nuke_variants/nuke_4
execute if score #roll osc_nuke_random matches 5 run function orbital_strike_cannon:payload/nuke_variants/nuke_5
execute if score #roll osc_nuke_random matches 6 run function orbital_strike_cannon:payload/nuke_variants/nuke_6
execute if score #roll osc_nuke_random matches 7 run function orbital_strike_cannon:payload/nuke_variants/nuke_7
execute if score #roll osc_nuke_random matches 8 run function orbital_strike_cannon:payload/nuke_variants/nuke_8
execute if score #roll osc_nuke_random matches 9 run function orbital_strike_cannon:payload/nuke_variants/nuke_9
execute if score #roll osc_nuke_random matches 10 run function orbital_strike_cannon:payload/nuke_variants/nuke_10
execute if score #roll osc_nuke_random matches 11 run function orbital_strike_cannon:payload/nuke_variants/nuke_11
execute if score #roll osc_nuke_random matches 12 run function orbital_strike_cannon:payload/nuke_variants/nuke_12
execute if score #roll osc_nuke_random matches 13 run function orbital_strike_cannon:payload/nuke_variants/nuke_13
execute if score #roll osc_nuke_random matches 14 run function orbital_strike_cannon:payload/nuke_variants/nuke_14
execute if score #roll osc_nuke_random matches 15 run function orbital_strike_cannon:payload/nuke_variants/nuke_15
execute if score #roll osc_nuke_random matches 16 run function orbital_strike_cannon:payload/nuke_variants/nuke_16
execute if score #roll osc_nuke_random matches 17 run function orbital_strike_cannon:payload/nuke_variants/nuke_17
execute if score #roll osc_nuke_random matches 18 run function orbital_strike_cannon:payload/nuke_variants/nuke_18
execute if score #roll osc_nuke_random matches 19 run function orbital_strike_cannon:payload/nuke_variants/nuke_19
execute if score #roll osc_nuke_random matches 20 run function orbital_strike_cannon:payload/nuke_variants/nuke_20
execute if score #roll osc_nuke_random matches 21 run function orbital_strike_cannon:payload/nuke_variants/nuke_21
execute if score #roll osc_nuke_random matches 22 run function orbital_strike_cannon:payload/nuke_variants/nuke_22
execute if score #roll osc_nuke_random matches 23 run function orbital_strike_cannon:payload/nuke_variants/nuke_23
execute if score #roll osc_nuke_random matches 24 run function orbital_strike_cannon:payload/nuke_variants/nuke_24
execute if score #roll osc_nuke_random matches 25 run function orbital_strike_cannon:payload/nuke_variants/nuke_25
execute if score #roll osc_nuke_random matches 26 run function orbital_strike_cannon:payload/nuke_variants/nuke_26