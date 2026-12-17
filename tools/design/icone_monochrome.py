#!/usr/bin/env python3
"""Produit la couche monochrome de l'icône (icônes à thème d'Android 13 et plus).

Android ne retient de cette couche que l'opacité et la teinte selon le thème du
téléphone. Utiliser le portrait couleur tel quel donnerait une silhouette pleine ;
on dérive donc l'opacité des zones sombres du portrait (traits, ombres), limitées
à sa silhouette, ce qui garde un portrait gravé lisible.

Usage :
    python tools/design/icone_monochrome.py \
        app/src/main/res/drawable-nodpi/ic_launcher_proust_portrait.png \
        app/src/main/res/drawable-nodpi/ic_launcher_proust_monochrome.png
"""

import sys

import numpy as np
from PIL import Image, ImageOps

# Obscurité (0 = blanc, 1 = noir) en deçà de laquelle le pixel disparaît, et au-delà
# de laquelle il est entièrement opaque ; valeurs retenues après comparaison visuelle.
SEUIL_BAS = 0.35
SEUIL_HAUT = 0.75


def main(source: str, destination: str) -> None:
    portrait = Image.open(source).convert("RGBA")
    silhouette = np.asarray(portrait.getchannel("A"), dtype=float) / 255
    obscurite = np.asarray(ImageOps.invert(ImageOps.grayscale(portrait.convert("RGB"))), dtype=float) / 255
    opacite = np.clip((obscurite - SEUIL_BAS) / (SEUIL_HAUT - SEUIL_BAS), 0, 1) * silhouette
    couche = Image.new("LA", portrait.size, (0, 0))
    couche.putalpha(Image.fromarray((opacite * 255).astype("uint8")))
    couche.save(destination, optimize=True)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
