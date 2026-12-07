# Get all them shulker boxes
function orbital_strike_cannon:get/get_nuke_shulker
function orbital_strike_cannon:get/get_stab_shulker
function orbital_strike_cannon:get/get_lawnuke_shulker
function orbital_strike_cannon:get/get_wither_cannon_rod_shulker
function orbital_strike_cannon:get/get_wolf_rod_shulker
function orbital_strike_cannon:get/get_arrow_shot_shulker

# 50 new orbitals
function orbital_strike_cannon:get/get_all_new

# get tutorial book
give @s written_book[written_book_content={pages:[[["Watch the video to learn how to set the Stasis Rods!\n\n\n",{"text":"YouTube Video","underlined":true,"color":"#ff0000","click_event":{"action":"open_url","url":"https://www.youtube.com/watch?v=5BTCWfjEi5A"}}]]],title:"Stasis Rods",author:Shanahan_7,generation:3},enchantment_glint_override=false,enchantments={vanishing_curse:1},tooltip_display={hidden_components:[enchantments,written_book_content]}]

# Get Leowook Nuke Shot and Jaden Rod
function orbital_strike_cannon:get/get_leowook_nuke
function jaden:get_jaden_rod

# Get all Stasis rods
function stasistp:get_stasis_1
function stasistp:get_stasis_2
function stasistp:get_stasis_3
function stasistp:get_stasis_4
function stasistp:get_stasis_5

playsound minecraft:entity.experience_orb.pickup ambient @s
tellraw @s [{"text":"✔ Everything given! ","color":"green","bold":false}]
