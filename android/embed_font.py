"""Generate the same public symbols as the desktop sayopack cembed tool."""
import pathlib
import sys

source, output = map(pathlib.Path, sys.argv[1:])
data = source.read_bytes()
tmp = output.with_suffix('.tmp')
with tmp.open('w', encoding='ascii') as f:
    f.write('#include <stddef.h>\nconst unsigned char font_fallback_ttf[] = {\n')
    for i in range(0, len(data), 24):
        f.write(','.join(map(str, data[i:i+24])) + ',\n')
    f.write('};\nconst size_t font_fallback_ttf_size = %d;\n' % len(data))
tmp.replace(output)
