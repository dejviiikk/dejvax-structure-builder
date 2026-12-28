"""Maintain the Easy Building Mode strings in both supported languages."""
import json
from pathlib import Path

strings = {
    'easy_build': ('Build a building', 'Postavit budovu'),
    'easy_templates': ('My templates', 'Moje šablony'),
    'easy_history': ('Building history', 'Historie staveb'),
    'easy_settings': ('Settings', 'Nastavení'),
    'next': ('Next', 'Další'),
    'easy_choose_position': ('Choose position in world', 'Vybrat pozici ve světě'),
    'easy_step': ('Step %s of %s', 'Krok %s ze %s'),
    'easy_size_small': ('Small', 'Malá'),
    'easy_size_medium': ('Medium', 'Střední'),
    'easy_size_large': ('Large', 'Velká'),
    'easy_dimensions': ('%s × %s blocks · height %s · floors %s', '%s × %s bloků · výška %s · pater %s'),
    'easy_type_hint_house': ('A home for your family', 'Bydlení pro rodinu'),
    'easy_type_hint_apartments': ('Homes around a shared hall', 'Byty se společnou chodbou'),
    'easy_type_hint_supermarket': ('A spacious grocery store', 'Prostorná prodejna potravin'),
    'easy_type_hint_shop': ('A small neighborhood store', 'Menší místní prodejna'),
    'easy_type_hint_warehouse': ('Storage and loading space', 'Prostor pro skladování'),
    'easy_type_hint_hall': ('An open industrial building', 'Otevřený průmyslový prostor'),
    'easy_advanced': ('Advanced settings ▸', 'Pokročilé nastavení ▸'),
    'easy_advanced_close': ('Advanced settings ▾', 'Pokročilé nastavení ▾'),
    'easy_advanced_page': ('More options (%s/%s)', 'Další volby (%s/%s)'),
    'easy_advanced_generator': ('Advanced building editor', 'Pokročilý editor budovy'),
    'easy_option': ('%s: %s', '%s: %s'),
    'easy_invalid_settings': ('These settings cannot be combined. Check dimensions, floors and garage.', 'Tyto volby nelze kombinovat. Zkontroluj rozměry, patra a garáž.'),
    'easy_preview': ('Check your building', 'Prohlédnout budovu'),
    'easy_pick_again': ('Pick another position', 'Vybrat jinou pozici'),
    'easy_next_variant': ('Try another variant', 'Zkusit jinou variantu'),
    'easy_selected_building': ('The selected building', 'Vybraná budova'),
    'easy_world_pick': ('Right-click a block with the tool to place the preview.', 'Pravým klikem nástroje na blok vyber místo pro náhled.'),
    'easy_world_pick_back': ('B: back to settings · %s: cancel plan', 'B: zpět k nastavení · %s: zrušit plán'),
    'easy_world_preview': ('Preview only — the world has not changed. B: review / back', 'Pouze náhled — svět se nemění. B: prohlídka / zpět'),
    'easy_world_move': ('Move: %s %s %s %s · Height: %s / %s', 'Posun: %s %s %s %s · Výška: %s / %s'),
    'easy_world_actions': ('%s: rotate · %s: confirm building · %s: cancel', '%s: otočit · %s: potvrdit stavbu · %s: zrušit'),
}
options = {
    'type': [('house', 'Family house', 'Rodinný dům'), ('apartments', 'Apartment building', 'Bytový dům'), ('supermarket', 'Supermarket', 'Supermarket'), ('shop', 'Small shop', 'Menší obchod'), ('warehouse', 'Warehouse', 'Sklad'), ('hall', 'Industrial hall', 'Průmyslová hala')],
    'style': [('modern', 'Modern', 'Moderní'), ('traditional', 'Traditional', 'Tradiční')],
    'palette': [('light', 'Light', 'Světlá'), ('warm', 'Warm colors', 'Teplé barvy'), ('dark', 'Dark', 'Tmavá'), ('brick', 'Brick', 'Cihlová')],
    'roof': [('flat', 'Flat roof', 'Plochá'), ('gable', 'Gable roof', 'Sedlová'), ('hip', 'Hip roof', 'Valbová')],
    'facade': [('plain', 'Plain', 'Hladká'), ('bands', 'Horizontal bands', 'Vodorovné pásy'), ('pillars', 'Pillars', 'Pilíře')],
    'entrance': [('front', 'Front', 'Vpředu'), ('back', 'Back', 'Vzadu'), ('left', 'Left side', 'Vlevo'), ('right', 'Right side', 'Vpravo')],
    'garage': [('none', 'No garage', 'Bez garáže'), ('left', 'Left garage', 'Garáž vlevo'), ('right', 'Right garage', 'Garáž vpravo')],
    'windows': [('1', 'Narrow', 'Úzká'), ('2', 'Medium', 'Střední'), ('3', 'Wide', 'Široká')],
    'mode': [('safe', 'Preserve existing blocks', 'Zachovat existující bloky'), ('replace', 'Replace ordinary blocks', 'Přepsat běžné bloky'), ('carve', 'Replace and clear space', 'Přepsat a vyčistit prostor')],
}
keys = {
    'rotate': ('Rotate building', 'Otočit budovu'), 'left': ('Move west', 'Posun na západ'), 'right': ('Move east', 'Posun na východ'),
    'forward': ('Move north', 'Posun na sever'), 'back': ('Move south', 'Posun na jih'), 'up': ('Raise foundations', 'Zvýšit základy'),
    'down': ('Lower foundations', 'Snížit základy'), 'confirm': ('Confirm building', 'Potvrdit stavbu'), 'cancel': ('Cancel plan', 'Zrušit plán'),
}
root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/dejvax_structure_builder/lang'
for index, language in enumerate(('en_us', 'cs_cz')):
    path = root / (language + '.json')
    data = json.loads(path.read_text(encoding='utf-8'))
    data.update({'ui.dejvax_structure_builder.' + k: v[index] for k, v in strings.items()})
    for kind, choices in options.items():
        for value, en, cs in choices:
            data['ui.dejvax_structure_builder.option_' + kind + '_' + value] = (en, cs)[index]
    data.update({'key.dejvax_structure_builder.' + k: v[index] for k, v in keys.items()})
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
