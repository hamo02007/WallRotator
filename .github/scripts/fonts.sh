#!/usr/bin/env bash
# بينزّل خطوط مجانية مفتوحة المصدر (Google Fonts) لساعة القفل.
# لو أي خط فشل في التحميل، التطبيق بيستخدم خط بديل من النظام — البناء مش هيفشل.
DEST="$1/app/src/main/assets/fonts"
mkdir -p "$DEST"
BASE="https://raw.githubusercontent.com/google/fonts/main"
get() {
  local out="$1"; shift
  for path in "$@"; do
    if curl -fsSL --retry 2 -o "$DEST/$out" "$BASE/$path"; then
      size=$(stat -c%s "$DEST/$out")
      magic=$(head -c4 "$DEST/$out" | od -An -tx1 | tr -d ' \n')
      if [ "$size" -gt 10000 ] && { [ "$magic" = "00010000" ] || [ "$magic" = "4f54544f" ] || [ "$magic" = "74727565" ]; }; then
        echo "✔ $out ($size bytes)"; return 0
      fi
    fi
  done
  rm -f "$DEST/$out"; echo "⚠ $out مش متاح — هيتستخدم خط بديل"
}
get rounded.ttf  "ofl/nunito/Nunito%5Bwght%5D.ttf"
get stencil.ttf  "ofl/sairastencilone/SairaStencilOne-Regular.ttf"
get serif.ttf    "ofl/playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf"
get slab.ttf     "apache/robotoslab/RobotoSlab%5Bwght%5D.ttf" "ofl/robotoslab/RobotoSlab%5Bwght%5D.ttf"
get stretch.ttf  "ofl/bebasneue/BebasNeue-Regular.ttf"
get digital.ttf  "ofl/orbitron/Orbitron%5Bwght%5D.ttf"
get neon.ttf     "ofl/monoton/Monoton-Regular.ttf"
get sans.ttf     "ofl/comfortaa/Comfortaa%5Bwght%5D.ttf"
ls -la "$DEST"
exit 0
