# Unstable Units (Fabric, Minecraft 26.2)

Port of the Bedrock addon "All The Armies V3.62".

**Ported:** 210 soldiers (`/summon unstableunits:<name>`, e.g. `unstableunits:sleepy_member`) with their original skins (random variant per soldier), health, damage, speed, follow range, name and armour/weapon loadout; 117 items in a creative tab; Totems (`totem_of_<legion>`) summon 5 soldiers of that legion when used on a block.

**Not ported yet:** the Script API systems (follow/formation menus, wars, ships, cannons, portals, rods, abilities), the travel portal block, the .mcstructure banners/structures, enchantments and armour trims on gear, custom item textures (items use vanilla models), riptide/glide/block animations.

Build: push to GitHub; the Actions run builds the jar (artifact `all-the-armies-jar`). Never compiled locally (no access to Minecraft 26.2 here); fix any signature errors from the build log.
