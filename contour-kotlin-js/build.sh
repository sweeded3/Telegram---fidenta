set -eu
cd "$(dirname "$0")"
C=${COMPILER_DIR:-../compiler}
KLIB=$(echo lib/*.klib | tr ' ' ':')
mkdir -p tmp dist
compile(){ java -Xmx1500m -cp "$C/*" org.jetbrains.kotlin.cli.js.K2JSCompiler -libraries "$KLIB" -ir-output-name contour "$@"; }
compile -Xplugin="$C/plugin.jar" -Xir-produce-klib-file -ir-output-dir "$PWD/tmp" core/*.kt Telegram.kt
compile -Xir-produce-js -Xir-dce -Xinclude="$PWD/tmp/contour.klib" -ir-output-dir "$PWD/dist" -main call
cp dist/contour.js public/
