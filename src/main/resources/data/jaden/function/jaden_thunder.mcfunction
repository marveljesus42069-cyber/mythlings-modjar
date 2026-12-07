#set weather to thunder
execute in minecraft:overworld if items entity @s weapon minecraft:fishing_rod[minecraft:custom_data={Jaden:1010},custom_name={text:"Jaden_MAN Rod"}] run weather thunder


#get jaden's trident
execute as @s run give @s minecraft:trident[enchantments={riptide:3,unbreaking:3,mending:1,vanishing_curse:1},custom_name="Treasure",lore=[{text:"Rest in peace Jaden_MAN.. You will be missed", italic:false,color:aqua}]] 1