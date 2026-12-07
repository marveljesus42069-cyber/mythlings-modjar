# Reset the nuke sequence for the player. This is useful if the player wants to cancel the current nuke sequence and start over.
scoreboard players set #roll osc_nuke_random -1
tellraw @s ["",{"text":"[Orbital Strike Cannon]","bold":true,"color":"red"},{"text":" Nuke sequence reset.","color":"red"}]
playsound minecraft:entity.experience_orb.pickup