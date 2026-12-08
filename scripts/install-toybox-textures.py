"""Install authored toybox PNGs unchanged. Run again after painting their source files."""
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'textures/Toybox'
DESTINATION = ROOT / 'src/main/resources/assets/chickensrandomthings/textures/gui/toybox'
ITEM_SOURCE = SOURCE / 'ToyBox.png'
ITEM_DESTINATION = ROOT / 'src/main/resources/assets/chickensrandomthings/textures/item/toybox.png'
ART = {
    'dimensions': 'ChibiDimensionBlock',
    'gates': 'ChibiGate',
    'signs': 'ChibiSign',
    'lights': 'ChibiSimpleLight',
    'scraping': 'ChibiScrapingTable',
    'particles': 'ChibiParticleEmitter',
    'box-background': 'box-background',
}

def main():
    if not ITEM_SOURCE.is_file():
        raise FileNotFoundError(ITEM_SOURCE)
    for source in ART.values():
        if not (SOURCE / f'{source}.png').is_file():
            raise FileNotFoundError(SOURCE / f'{source}.png')
    DESTINATION.mkdir(parents=True, exist_ok=True)
    for category, source in ART.items():
        shutil.copyfile(SOURCE / f'{source}.png', DESTINATION / f'{category}.png')
    ITEM_DESTINATION.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ITEM_SOURCE, ITEM_DESTINATION)
    print('Installed category textures, box background and Toybox item sprite; enchantments use the native book.')

if __name__ == '__main__':
    main()
