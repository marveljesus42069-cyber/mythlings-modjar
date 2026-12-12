#!/usr/bin/env bash
# Dumps public signatures of the real Minecraft 26.2 / Fabric API classes this mod touches.
OUT=${1:-api-dump.txt}
: > "$OUT"
MC=$(find ~/.gradle "$GITHUB_WORKSPACE/.gradle" -name '*.jar' -size +15M 2>/dev/null | grep -iE 'minecraft' | grep -viE 'sources|natives|lwjgl|server' | head -5)
echo "MC jars: $MC" >> "$OUT"
mkdir -p /tmp/fapi && cd /tmp/fapi
FJ=$(find ~/.gradle "$GITHUB_WORKSPACE/.gradle" -name '*.jar' 2>/dev/null | grep -i fabric | grep -viE 'sources|loom-cache/.*mappings')
echo "FABRIC JARS:" >> "$OUT"; echo "$FJ" >> "$OUT"
for j in $FJ; do unzip -q -o "$j" 'META-INF/jars/*.jar' -d /tmp/fapi 2>/dev/null; done
for j in $FJ; do cp "$j" /tmp/fapi/ 2>/dev/null; done
CP="$(echo $MC | tr ' ' ':'):$(find /tmp/fapi -name '*.jar' | tr '\n' ':')$(find ~/.gradle -name 'fabric-loader-*.jar' ! -name '*sources*' | head -1)"
first=$(echo $MC | awk '{print $1}')
echo "== candidate classes ==" >> "$OUT"
jar tf $first | grep -E 'net/minecraft/(client/gui/(GuiGraphics|Font)|client/input/|world/inventory/(Click|Container)|client/KeyMapping|client/multiplayer/MultiPlayerGameMode|world/damagesource/DamageSource)' | grep -v '\$' | head -80 >> "$OUT"
for j in $(find /tmp/fapi -name '*.jar'); do jar tf $j | grep -E 'api/client/(rendering|screen|hud)' | grep -v '\$'; done | head -80 >> "$OUT"
CLASSES="net.minecraft.client.gui.GuiGraphicsExtractor net.minecraft.client.gui.Font net.minecraft.client.gui.screens.Screen net.minecraft.client.input.KeyEvent net.minecraft.client.input.MouseButtonEvent net.minecraft.client.KeyMapping net.minecraft.client.multiplayer.MultiPlayerGameMode net.minecraft.client.gui.screens.inventory.AbstractContainerScreen net.minecraft.client.gui.components.Button net.minecraft.client.gui.components.EditBox net.minecraft.client.gui.components.AbstractSliderButton net.minecraft.client.gui.components.AbstractWidget net.minecraft.client.gui.components.events.AbstractContainerEventHandler net.minecraft.world.damagesource.DamageSource net.minecraft.tags.ItemTags net.minecraft.client.resources.language.I18n net.minecraft.client.Options net.minecraft.client.Minecraft net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen net.fabricmc.fabric.api.client.screen.v1.ScreenEvents net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements net.minecraft.client.player.LocalPlayer net.minecraft.world.inventory.Slot net.minecraft.client.gui.Gui net.minecraft.client.gui.Hud net.minecraft.resources.Identifier com.mojang.blaze3d.platform.InputConstants net.fabricmc.fabric.api.client.screen.v1.ScreenEvents\$AfterExtract net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper net.minecraft.client.gui.components.Renderable net.minecraft.client.DeltaTracker net.minecraft.client.gui.screens.Screen net.fabricmc.fabric.api.client.screen.v1.ScreenEvents net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents"
for c in $CLASSES; do echo "=== $c" >> "$OUT"; javap -public -cp "$CP" "$c" 2>&1 | head -400 >> "$OUT"; done
# any class that looks like the old ClickType
for n in $(jar tf $first | grep -E 'world/inventory/(ClickType|ContainerInput)' | sed 's/\.class//; s#/#.#g' | grep -v '\$'); do echo "=== $n" >> "$OUT"; javap -public -cp "$CP" "$n" 2>&1 | head -40 >> "$OUT"; done
