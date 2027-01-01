#!/usr/bin/env python3
"""Applies 26.3 API fixes to the MinePhone sources before compiling."""
import os
import sys

def main():
    root = sys.argv[1] if len(sys.argv) > 1 else '.'
    src = os.path.join(root, 'src', 'main', 'java')
    if not os.path.isdir(src):
        print('no src dir')
        return 1
    changed = []
    for r, d, fs in os.walk(src):
        for f in fs:
            if not f.endswith('.java'):
                continue
            p = os.path.join(r, f)
            s = open(p, encoding='utf-8').read()
            o = s
            # 26.3 API renames
            s = s.replace('.getGameProfile().getName()', '.getScoreboardName()')
            s = s.replace('BuiltInRegistries.ITEM.get(', 'BuiltInRegistries.ITEM.getValue(')
            s = s.replace('.asInt(', '.getAsInt(')
            # ServerPlayer.drop needs a Prediction argument
            if '.drop(stack, false)' in s:
                s = s.replace('.drop(stack, false)', '.drop(stack, false, Prediction.SERVER_ONLY)')
                if 'import net.minecraft.util.Prediction;' not in s:
                    lines = s.split('\n')
                    for i in range(len(lines) - 1, -1, -1):
                        if lines[i].startswith('import '):
                            lines.insert(i + 1, 'import net.minecraft.util.Prediction;')
                            break
                    s = '\n'.join(lines)
            # Key binding: no GLFW constants in 26.3, pass the char code
            if f == 'MinePhoneClient.java':
                s = s.replace('import org.lwjgl.glfw.GLFW;\n', '')
                s = s.replace('GLFW.GLFW_KEY_P', "'P'")
            # No hasPermissions on ServerPlayer
            if f == 'MarketplaceManager.java':
                s = s.replace('                boolean admin = player.hasPermissions(2);\n', '')
                s = s.replace('if (!admin && !l.get("sellerUuid").getAsString().equals(player.getStringUUID())) return "Not your listing";',
                              'if (!l.get("sellerUuid").getAsString().equals(player.getStringUUID())) return "Not your listing";')
            # mobInteract must be public in 26.3 Villager
            if f == 'EconomyVillagerEntity.java':
                s = s.replace('protected InteractionResult mobInteract(', 'public InteractionResult mobInteract(')
            # contactList returns JsonArray
            if f == 'MessagingManager.java':
                s = s.replace('public static JsonObject contactList(MinecraftServer server, UUID owner) {',
                              'public static JsonArray contactList(MinecraftServer server, UUID owner) {')
            # SoundEvents fields that are plain SoundEvent in 26.3
            if f == 'SoundSynth.java':
                s = s.replace('SoundEvents.AMETHYST_BLOCK_CHIME.value()', 'SoundEvents.AMETHYST_BLOCK_CHIME')
                s = s.replace('SoundEvents.EXPERIENCE_ORB_PICKUP.value()', 'SoundEvents.EXPERIENCE_ORB_PICKUP')
            # KeyEvent has no scancode() in 26.3
            if f == 'PhoneScreen.java':
                s = s.replace('current.keyPressed(keyCode, event.scancode(), event.modifiers())', 'current.keyPressed(keyCode, 0, 0)')
            if s != o:
                open(p, 'w', encoding='utf-8').write(s)
                changed.append(os.path.relpath(p, root))
    print('patched', len(changed), 'files')
    for c in changed:
        print('  ', c)
    return 0

if __name__ == '__main__':
    sys.exit(main())
