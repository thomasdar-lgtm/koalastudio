"""Ajoute (ou remplace) la fiche Koalastudio à la fin d'un .mp4 : python3 fiche.py video.mp4 "Titre" "Description" vignette_ms"""
import json, struct, sys
M = b'KOALASTUDIO1'
def ajouter(f, titre, description, vignette=1500):
    b = open(f, 'rb').read()
    i = b.rfind(M)
    if i > 0 and i > len(b) - 16384: b = b[:i - 8]
    d = M + json.dumps({'titre': titre, 'description': description, 'vignette': int(vignette)}, ensure_ascii=False).encode()
    open(f, 'wb').write(b + struct.pack('>I', len(d) + 8) + b'free' + d)
if __name__ == '__main__': ajouter(*sys.argv[1:])
