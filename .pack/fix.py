#!/usr/bin/env python3
"""Applies Minecraft 26.1.2 API fixes to the MinePhone sources before compiling."""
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
            # 26.1.2: ServerPlayer.drop(ItemStack, boolean) has no Prediction argument
            s = s.replace('player.drop(stack, false, Prediction.SERVER_ONLY)', 'player.drop(stack, false)')
            s = s.replace('buyer.drop(stack, false, Prediction.SERVER_ONLY)', 'buyer.drop(stack, false)')
            s = s.replace('import net.minecraft.util.Prediction;\n', '')
            s = s.replace('import net.minecraft.util.Prediction;\r\n', '')
            # 26.1.2: current screen is Minecraft.screen, not Minecraft.gui.screen()
            s = s.replace('client.gui.screen()', 'client.screen')
            s = s.replace('client.gui.setScreen(', 'client.setScreen(')
            s = s.replace('this.minecraft.gui.setScreen(', 'this.minecraft.setScreen(')
            s = s.replace('.minecraft.gui.setScreen(', '.minecraft.setScreen(')
            s = s.replace('mc.gui.setScreen(', 'mc.setScreen(')
            # 26.1.2: HUD visibility is Options.hideGui
            s = s.replace('mc.gui.hud.isHidden()', 'mc.options.hideGui')
            # 26.1.2: framebuffer access is Minecraft.getMainRenderTarget()
            s = s.replace('mc.gameRenderer.mainRenderTarget()', 'mc.getMainRenderTarget()')
            if s != o:
                open(p, 'w', encoding='utf-8').write(s)
                changed.append(os.path.relpath(p, root))
    print('patched', len(changed), 'files')
    for c in changed:
        print('  ', c)
    return 0

if __name__ == '__main__':
    sys.exit(main())
